package com.example.ofcapp.domain.model.clubstats

import kotlin.time.Instant

data class ClubStats(
    val clubName: String,
    val totalMatches: Int,
    val wins: Int,
    val draws: Int,
    val losses: Int,
    val players: List<String> = emptyList(),
    val playerStats: List<ClubPlayerStats> = emptyList(),
    val playersByCategory: Map<ClubPlayerCategory, List<String>> = ClubPlayerCategory.emptyMap(),
    val recentResults: List<ClubMatchResult> = emptyList(),
    val recentResultsError: String? = null,
    val playerStatsUnavailable: Boolean = false,
)

data class ClubMatchResult(
    val matchId: String?,
    val opponentClubId: String,
    val opponentName: String?,
    val ourGoals: Int,
    val opponentGoals: Int,
    val playedAt: Instant?,
) {
    val score: String get() = "$ourGoals:$opponentGoals"
}

enum class ProClubMatchType(val apiValue: String) {
    LEAGUE("leagueMatch"),
    PLAYOFFS("playoffMatch"),
    FRIENDLIES("friendlyMatch"),
}

enum class ClubPlayerCategory {
    GOALKEEPER,
    DEFENDER,
    MIDFIELDER,
    STRIKER,
    UNKNOWN,
    ;

    companion object {
        fun emptyMap(): Map<ClubPlayerCategory, List<String>> = mapOf(
            GOALKEEPER to emptyList(),
            DEFENDER to emptyList(),
            MIDFIELDER to emptyList(),
            STRIKER to emptyList(),
        )
    }
}

data class ClubPlayerStats(val playerName: String, val matches: Int, val goals: Int, val assists: Int, val passSuccessRate: Int)
