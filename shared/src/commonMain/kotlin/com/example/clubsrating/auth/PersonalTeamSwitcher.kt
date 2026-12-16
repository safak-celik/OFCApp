package com.example.clubsrating.auth

data class TeamChoice(val teamId: String, val displayName: String, val isActive: Boolean)

/** Lists the account's teams and switches the active one without going through the team overview. */
interface PersonalTeamSwitcher {
    suspend fun teams(): Result<List<TeamChoice>>

    /** Selects the team and leaves the current team context; the app then opens the selected team. */
    suspend fun switchTo(teamId: String): Result<Unit>
}
