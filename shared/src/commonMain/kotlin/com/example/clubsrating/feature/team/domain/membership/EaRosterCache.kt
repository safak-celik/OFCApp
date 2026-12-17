package com.example.clubsrating.feature.team.domain.membership

/** The last EA roster that could be loaded for a team, kept on this device. */
interface EaRosterCache {
    fun load(teamId: String): List<String>

    fun save(
        teamId: String,
        names: List<String>,
    )
}
