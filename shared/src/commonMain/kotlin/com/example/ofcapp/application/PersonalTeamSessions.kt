package com.example.ofcapp.application

import com.example.ofcapp.auth.LoginSession
import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.auth.PersonalTeamExit
import com.example.ofcapp.auth.PersonalTeamSwitcher
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.auth.TeamChoice
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.domain.usecase.config.LoadDynamicClubConfigUseCase
import com.example.ofcapp.feature.team.domain.membership.ActiveTeamRepository
import com.example.ofcapp.feature.team.domain.membership.TeamMembershipRepository
import com.example.ofcapp.feature.team.domain.membership.TeamMembershipSummary
import com.example.ofcapp.feature.team.domain.model.TeamRole
import com.example.ofcapp.notifications.PersonalPushRegistration
import kotlinx.coroutines.CancellationException

/**
 * Hands a personal-account membership to the team features through the shared session objects:
 * LoginSessionStore (player, host, team id) and ActiveClub (Firestore id and EA club). The team's player and
 * host names are fed into PlayerDirectory, which the voting screens read.
 */
class PersonalTeamSessions(
    private val activeTeam: ActiveTeamRepository,
    private val memberships: TeamMembershipRepository,
    private val loadDynamicClubConfig: LoadDynamicClubConfigUseCase,
) : PersonalTeamExit,
    PersonalTeamSwitcher {
    suspend fun activate(team: TeamMembershipSummary): Result<LoginSession> = try {
        val squad = memberships.loadSquad(team.teamId).getOrThrow()
        // Remote Config "blocked_clubs_json" lists EA club keys ("ea_<platform>_<id>"); it applies to their teams.
        val blockedKeys = loadDynamicClubConfig().getOrNull()?.blockedClubKeys.orEmpty()
        if (ClubDefinition.eaSearchKey(squad.platform, squad.eaClubId) in blockedKeys || team.teamId.lowercase() in blockedKeys) {
            throw TeamBlockedException()
        }
        PlayerDirectory.syncPlayersFromServer(team.teamId, squad.playerNames)
        PlayerDirectory.registerHostPlayersForClub(team.teamId, squad.hostNames)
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

    private suspend fun registerPushBestEffort() {
        try {
            PersonalPushRegistration.register()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
        }
    }
}

/** The team's EA club is blocked via Remote Config. */
class TeamBlockedException : Exception("This team is currently blocked.")
