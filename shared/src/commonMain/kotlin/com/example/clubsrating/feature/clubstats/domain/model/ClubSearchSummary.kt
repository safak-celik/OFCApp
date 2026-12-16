package com.example.clubsrating.feature.clubstats.domain.model

import kotlin.time.Instant

data class ClubSearchSummary(
    val currentDivision: ClubDivision?,
    val bestDivision: ClubDivision?,
    val winRatePercent: Int?,
    val errors: List<String> = emptyList(),
    val lastActivityAt: Instant? = null,
    val totalMatches: Int? = null,
    val leaderboardRank: Int? = null,
    val staleSince: Instant? = null,
)
