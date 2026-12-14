package com.example.ofcapp.feature.team.domain.membership

import com.example.ofcapp.feature.team.domain.model.TeamRole
import kotlinx.coroutines.flow.StateFlow

data class TeamMembershipSummary(val teamId: String, val displayName: String, val role: TeamRole, val playerId: String, val playerName: String)

interface TeamMembershipRepository {
    /** Active memberships of the signed-in personal account. */
    suspend fun myTeams(): Result<List<TeamMembershipSummary>>
}

/**
 * The team the app currently works in. Selecting re-reads the membership from the server, so role and player
 * profile are always current after a switch; the selection is stored per account and restored after a restart.
 */
interface ActiveTeamRepository {
    val activeTeam: StateFlow<TeamMembershipSummary?>

    suspend fun select(teamId: String): Result<TeamMembershipSummary>

    /** Restores the stored selection; drops it when the membership no longer exists. */
    suspend fun restore(): Result<TeamMembershipSummary?>

    fun clear()
}

/** Whether a verified personal account is signed in; bound to the account feature in the composition root. */
fun interface VerifiedAccountCheck {
    suspend fun hasVerifiedAccount(): Boolean
}
