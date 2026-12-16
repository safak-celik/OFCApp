package com.example.clubsrating.feature.team.domain.management

import com.example.clubsrating.feature.team.domain.model.TeamRole

data class TeamMember(val accountId: String, val playerName: String, val role: TeamRole, val isSelf: Boolean)

interface TeamManagementRepository {
    suspend fun loadMembers(teamId: String): Result<List<TeamMember>>

    /** Hosts only; the last host cannot be demoted. */
    suspend fun setRole(
        teamId: String,
        accountId: String,
        role: TeamRole,
    ): Result<Unit>

    /** Hosts remove others; any member removes themself (leave). The last host cannot leave. */
    suspend fun removeMember(
        teamId: String,
        accountId: String,
    ): Result<Unit>

    suspend fun leave(teamId: String): Result<Unit>

    /** Deletes team, memberships and invitations; [confirmName] must equal the team name. */
    suspend fun deleteTeam(
        teamId: String,
        confirmName: String,
    ): Result<Unit>
}

sealed class TeamManagementException(message: String) : Exception(message) {
    class LastHost : TeamManagementException("The last host cannot leave or be demoted.")

    class NotHost : TeamManagementException("Only hosts can manage the team.")

    class FounderProtected : TeamManagementException("The founder cannot be removed or demoted by other hosts.")

    class ConfirmationMismatch : TeamManagementException("The team name does not match.")
}
