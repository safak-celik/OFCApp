package com.example.clubsrating.feature.clubstats.data.repository

import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

data class EaCacheConfig(
    val matches: Duration = 5.minutes,
    val currentDivision: Duration = 5.minutes,
    val overallStats: Duration = 5.minutes,
    val memberStats: Duration = 5.minutes,
    val currentSeasonRank: Duration = 5.minutes,
    val bestDivision: Duration = 5.minutes,
    val allTimeRank: Duration = 30.minutes,
    val maxEntries: Int = 256,
    val maxTextBytes: Long = 8L * 1024 * 1024,
) {
    init {
        require(
            listOf(matches, currentDivision, overallStats, memberStats, currentSeasonRank, bestDivision, allTimeRank)
                .all { it.isFinite() && it >= Duration.ZERO },
        ) { "EA cache durations must be finite and non-negative." }
        require(maxEntries > 0 && maxTextBytes > 0) { "EA cache limits must be positive." }
    }
}
