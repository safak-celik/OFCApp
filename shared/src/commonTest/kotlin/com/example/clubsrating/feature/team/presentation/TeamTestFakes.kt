package com.example.clubsrating.feature.team.presentation

import com.example.clubsrating.feature.team.domain.invitation.CreatedInvitation
import com.example.clubsrating.feature.team.domain.invitation.ImportedPlayers
import com.example.clubsrating.feature.team.domain.invitation.InvitationTarget
import com.example.clubsrating.feature.team.domain.invitation.JoinedTeam
import com.example.clubsrating.feature.team.domain.invitation.TeamInvitationRepository
import com.example.clubsrating.feature.team.domain.invitation.TeamPlayer
import com.example.clubsrating.feature.team.domain.invitation.TeamRoster
import com.example.clubsrating.feature.team.domain.management.TeamManagementRepository
import com.example.clubsrating.feature.team.domain.management.TeamMember
import com.example.clubsrating.feature.team.domain.membership.ActiveTeamRepository
import com.example.clubsrating.feature.team.domain.membership.TeamMembershipRepository
import com.example.clubsrating.feature.team.domain.membership.TeamMembershipSummary
import com.example.clubsrating.feature.team.domain.membership.TeamSquad
import com.example.clubsrating.feature.team.domain.model.TeamRole
import com.example.clubsrating.feature.team.domain.registration.EaClub
import com.example.clubsrating.feature.team.domain.registration.EaClubDirectory
import com.example.clubsrating.feature.team.domain.registration.PersonalTeamRegistrationRepository
import com.example.clubsrating.feature.team.domain.registration.RegisteredTeam
import com.example.clubsrating.feature.team.domain.registration.RegistrationQuota
import kotlinx.coroutines.flow.MutableStateFlow

internal const val TEAM_ID = "pt_common-gen5_111"
internal const val TEAM_NAME = "Pro Clubs United"
internal val hostMembership = TeamMembershipSummary(TEAM_ID, TEAM_NAME, TeamRole.HOST, "p1", "Alex")
internal val memberMembership = TeamMembershipSummary("pt_common-gen5_222", "Riverside FC", TeamRole.MEMBER, "p2", "Alex")
internal val eaClub = EaClub(eaClubId = "111", platform = "common-gen5", name = TEAM_NAME)

internal class FakeMembershipRepository(var teamsResult: Result<List<TeamMembershipSummary>>) : TeamMembershipRepository {
    override suspend fun isActiveMember(teamId: String): Result<Boolean> = teamsResult.map { teams -> teams.any { it.teamId == teamId } }
    var loads = 0

    override suspend fun myTeams(): Result<List<TeamMembershipSummary>> {
        loads++
        return teamsResult
    }

    override suspend fun loadSquad(teamId: String): Result<TeamSquad> = Result.failure(UnsupportedOperationException())
}

/** Selecting reads the membership from [teams]; unknown teams fail like a membership that no longer exists. */
internal class FakeActiveTeamRepository(
    private val teams: List<TeamMembershipSummary> = listOf(hostMembership, memberMembership),
    active: TeamMembershipSummary? = null,
) : ActiveTeamRepository {
    override val activeTeam = MutableStateFlow(active)
    var selectFailure: Throwable? = null
    val selected = mutableListOf<String>()

    override suspend fun select(teamId: String): Result<TeamMembershipSummary> {
        selected += teamId
        selectFailure?.let { return Result.failure(it) }
        val team = teams.firstOrNull { it.teamId == teamId } ?: return Result.failure(NoSuchElementException(teamId))
        activeTeam.value = team
        return Result.success(team)
    }

    override suspend fun restore(): Result<TeamMembershipSummary?> = Result.success(activeTeam.value)

    override fun clear() {
        activeTeam.value = null
    }
}

internal class FakeTeamManagementRepository(var members: List<TeamMember>) : TeamManagementRepository {
    var operationResult: Result<Unit> = Result.success(Unit)
    val calls = mutableListOf<String>()

    override suspend fun loadMembers(teamId: String): Result<List<TeamMember>> = Result.success(members)

    override suspend fun setRole(
        teamId: String,
        accountId: String,
        role: TeamRole,
    ): Result<Unit> = record("role:$accountId:$role")

    override suspend fun removeMember(
        teamId: String,
        accountId: String,
    ): Result<Unit> = record("remove:$accountId")

    override suspend fun leave(teamId: String): Result<Unit> = record("leave:$teamId")

    override suspend fun deleteTeam(
        teamId: String,
        confirmName: String,
    ): Result<Unit> = record("delete:$teamId:$confirmName")

    private fun record(call: String): Result<Unit> {
        calls += call
        return operationResult
    }
}

internal class FakeInvitationRepository(var roster: TeamRoster = TeamRoster(listOf(TeamPlayer("p1", "Alex", isClaimed = true)), emptyList())) :
    TeamInvitationRepository {
    var createResult: Result<CreatedInvitation> = Result.success(CreatedInvitation("inv-1", "p2", "ABCDE23456", expiresAtMs = Long.MAX_VALUE))
    var redeemResult: Result<JoinedTeam> = Result.success(JoinedTeam(TEAM_ID, TEAM_NAME, "Sam"))
    var previewResult: Result<String> = Result.success(TEAM_NAME)
    val previewed = mutableListOf<String>()
    var revokeResult: Result<Unit> = Result.success(Unit)
    val created = mutableListOf<InvitationTarget>()
    val imported = mutableListOf<List<String>>()
    val redeemed = mutableListOf<String>()
    var rosterLoads = 0

    override suspend fun previewTeamName(code: String): Result<String> {
        previewed += code
        return previewResult
    }

    override suspend fun loadRoster(teamId: String): Result<TeamRoster> {
        rosterLoads++
        return Result.success(roster)
    }

    override suspend fun create(
        teamId: String,
        target: InvitationTarget,
    ): Result<CreatedInvitation> {
        created += target
        return createResult
    }

    override suspend fun importPlayers(
        teamId: String,
        playerNames: List<String>,
    ): Result<ImportedPlayers> {
        imported += playerNames
        roster = roster.copy(players = roster.players + playerNames.map { TeamPlayer("ea-$it", it, isClaimed = false) })
        return Result.success(ImportedPlayers(created = playerNames.size, skipped = 0))
    }

    override suspend fun revoke(
        teamId: String,
        invitationId: String,
    ): Result<Unit> = revokeResult

    override suspend fun redeem(code: String): Result<JoinedTeam> {
        redeemed += code
        return redeemResult
    }
}

internal class FakeEaClubDirectory(
    var clubs: Result<List<EaClub>> = Result.success(listOf(eaClub)),
    var players: Result<List<String>> = Result.success(listOf("Sam", " Alex ", "Kim", "Sam")),
) : EaClubDirectory {
    val queries = mutableListOf<String>()

    override suspend fun search(query: String): Result<List<EaClub>> {
        queries += query
        return clubs
    }

    override suspend fun playerNames(club: EaClub): Result<List<String>> = players
}

internal class FakeTeamRegistrationRepository : PersonalTeamRegistrationRepository {
    var registerResult: Result<RegisteredTeam> = Result.success(RegisteredTeam(TEAM_ID, "p1", TEAM_NAME))
    var disputeResult: Result<Unit> = Result.success(Unit)
    var availabilityResult: Result<Boolean> = Result.success(true)
    var quotaResult: Result<RegistrationQuota> = Result.success(RegistrationQuota(used = 0, max = 2))
    val registrations = mutableListOf<Pair<EaClub, String>>()
    val disputes = mutableListOf<String>()

    override suspend fun register(
        club: EaClub,
        playerName: String,
    ): Result<RegisteredTeam> {
        registrations += club to playerName
        return registerResult
    }

    override suspend fun isClubAvailable(club: EaClub): Result<Boolean> = availabilityResult

    override suspend fun quota(): Result<RegistrationQuota> = quotaResult

    override suspend fun reportDispute(
        club: EaClub,
        message: String,
    ): Result<Unit> {
        disputes += message
        return disputeResult
    }
}
