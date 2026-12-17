package com.example.clubsrating.application

import com.example.clubsrating.auth.LoginSession
import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.auth.PersonalSquadRefresher
import com.example.clubsrating.auth.PersonalTeamExit
import com.example.clubsrating.auth.PersonalTeamSwitcher
import com.example.clubsrating.auth.PlayerDirectory
import com.example.clubsrating.auth.TeamChoice
import com.example.clubsrating.config.ActiveClub
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.domain.usecase.config.LoadDynamicClubConfigUseCase
import com.example.clubsrating.feature.team.domain.membership.ActiveTeamRepository
import com.example.clubsrating.feature.team.domain.membership.TeamMembershipRepository
import com.example.clubsrating.feature.team.domain.membership.TeamMembershipSummary
import com.example.clubsrating.feature.team.domain.membership.TeamSquad
import com.example.clubsrating.feature.team.domain.model.TeamRole
import com.example.clubsrating.feature.team.domain.registration.EaClub
import com.example.clubsrating.feature.team.domain.registration.EaClubDirectory
import com.example.clubsrating.notifications.PersonalPushRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.milliseconds

/**
 * Hands a personal-account membership to the team features through the shared session objects:
 * LoginSessionStore (player, host, team id) and ActiveClub (Firestore id and EA club). The team's player and
 * host names are fed into PlayerDirectory, which the voting screens read.
 */
class PersonalTeamSessions(
    private val activeTeam: ActiveTeamRepository,
    private val memberships: TeamMembershipRepository,
    private val loadDynamicClubConfig: LoadDynamicClubConfigUseCase,
    private val eaClubDirectory: EaClubDirectory,
) : PersonalTeamExit,
    PersonalTeamSwitcher,
    PersonalSquadRefresher {
    suspend fun activate(team: TeamMembershipSummary): Result<LoginSession> = try {
        val squad = memberships.loadSquad(team.teamId).getOrThrow()
        // Remote Config "blocked_clubs_json" lists EA club keys ("ea_<platform>_<id>"); it applies to their teams.
        val blockedKeys = loadDynamicClubConfig().getOrNull()?.blockedClubKeys.orEmpty()
        if (ClubDefinition.eaSearchKey(squad.platform, squad.eaClubId) in blockedKeys || team.teamId.lowercase() in blockedKeys) {
            throw TeamBlockedException()
        }
        syncDirectory(team, squad)
        ActiveClub.setCurrent(ClubDefinition(team.teamId, squad.eaClubId, squad.platform, team.displayName))
        val session = LoginSession(
            playerName = team.playerName,
            isHost = team.role == TeamRole.HOST,
            clubKey = team.teamId,
            isPersonal = true,
        )
        LoginSessionStore.currentSession = session
        registerPushBestEffort()
        Result.success(session)
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }

    // Best effort: on failure the names from opening the team stay in place.
    override suspend fun refreshSquad() {
        val team = activeTeam.activeTeam.value ?: return
        val squad = memberships.loadSquad(team.teamId).getOrNull() ?: return
        syncDirectory(team, squad)
    }

    private suspend fun syncDirectory(
        team: TeamMembershipSummary,
        squad: TeamSquad,
    ) {
        PlayerDirectory.syncPlayersFromServer(team.teamId, squad.playerNames + loadEaRosterNames(squad, team))
        PlayerDirectory.syncRegisteredPlayers(team.teamId, squad.memberNames)
        PlayerDirectory.registerHostPlayersForClub(team.teamId, squad.hostNames)
    }

    override suspend fun teams(): Result<List<TeamChoice>> = memberships.myTeams().map { teams ->
        val activeId = activeTeam.activeTeam.value?.teamId
        teams.map { TeamChoice(teamId = it.teamId, displayName = it.displayName, isActive = it.teamId == activeId) }
    }

    // select() re-reads the membership first, so a failed switch keeps the current team open.
    override suspend fun switchTo(teamId: String): Result<Unit> = activeTeam.select(teamId).map {
        LoginSessionStore.clear()
        ActiveClub.resetToDefault()
    }

    override suspend fun exit() {
        LoginSessionStore.clear()
        ActiveClub.resetToDefault()
        activeTeam.clear()
    }

    /**
     * Everyone on the EA roster can be picked for a poll, also players who never installed the app. Best effort:
     * when EA does not answer in time, only the team's stored player profiles are offered.
     */
    private suspend fun loadEaRosterNames(
        squad: TeamSquad,
        team: TeamMembershipSummary,
    ): List<String> = try {
        withTimeoutOrNull(EA_ROSTER_TIMEOUT_MS.milliseconds) {
            eaClubDirectory.playerNames(EaClub(squad.eaClubId, squad.platform, team.displayName)).getOrNull()
        }.orEmpty()
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        emptyList()
    }

    private suspend fun registerPushBestEffort() {
        try {
            PersonalPushRegistration.register()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
        }
    }

    private companion object {
        const val EA_ROSTER_TIMEOUT_MS = 6_000L
    }
}

/** The team's EA club is blocked via Remote Config. */
class TeamBlockedException : Exception("This team is currently blocked.")
