package com.example.clubsrating.feature.team.domain.membership

enum class EaRosterSource {
    /** EA answered just now. */
    LIVE,

    /** EA could not be asked; these are the names from the last time it answered. */
    CACHED,

    /** EA could not be asked and has never answered on this device, so players are probably missing. */
    MISSING,
}

data class EaRoster(val names: List<String>, val source: EaRosterSource)
