package com.example.ofcapp.feature.team.domain.membership

import com.example.ofcapp.feature.team.domain.model.TeamRole

data class TeamMembershipSummary(val teamId: String, val displayName: String, val role: TeamRole, val playerName: String)

interface TeamMembershipRepository {
    /** Active memberships of the signed-in personal account. */
    suspend fun myTeams(): Result<List<TeamMembershipSummary>>
}

/** Whether a verified personal account is signed in; bound to the account feature in the composition root. */
fun interface VerifiedAccountCheck {
    suspend fun hasVerifiedAccount(): Boolean
}
