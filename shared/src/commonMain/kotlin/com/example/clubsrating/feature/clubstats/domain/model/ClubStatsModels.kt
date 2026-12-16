package com.example.clubsrating.feature.clubstats.domain.model

import com.example.clubsrating.core.error.AppError
import kotlin.math.roundToInt
import kotlin.time.Instant

data class ClubStats(
    val clubName: String,
    val totalMatches: Int,
    val wins: Int,
    val draws: Int,
    val losses: Int,
    val goalsScored: Int? = null,
    val goalsConceded: Int? = null,
    val players: List<String> = emptyList(),
    val playerStats: List<ClubPlayerStats> = emptyList(),
    val playersByCategory: Map<ClubPlayerCategory, List<String>> = ClubPlayerCategory.emptyMap(),
    val recentResults: List<ClubMatchResult> = emptyList(),
    val recentResultsError: String? = null,
    val recentResultsFailure: AppError? = null,
    /** Why some of the data is from the cache, when it is. */
    val staleError: AppError? = null,
    val playerStatsUnavailable: Boolean = false,
    val currentDivision: ClubDivision? = null,
    val leaderboardRank: Int? = null,
    val leaderboardRankError: String? = null,
    val currentDivisionError: String? = null,
    val bestDivision: ClubDivision? = null,
    val bestDivisionError: String? = null,
    val staleStatsSince: Instant? = null,
    val staleResultsSince: Instant? = null,
    val playoffSeasons: List<ClubPlayoffSeason>? = null,
    val playoffSeasonsError: String? = null,
) {
    val averageGoalsPerMatch = if (goalsScored != null && totalMatches > 0) {
        goalsScored.toDouble() / totalMatches
    } else {
        null
    }

    val averageGoalsConcededPerMatch = if (goalsConceded != null && totalMatches > 0) {
        goalsConceded.toDouble() / totalMatches
    } else {
        null
    }
}

data class ClubPlayoffSeason(val season: String, val division: ClubDivision?)

fun ClubStats.winRatePercent(): Int? = if (totalMatches > 0) {
    (wins.toDouble() / totalMatches * 100).roundToInt()
} else {
    null
}

// EA uses 1 for Elite and 2..6 for Divisions 1..5.
enum class ClubDivision(val eaId: Int, val number: Int?) {
    ELITE(1, null),
    DIVISION_1(2, 1),
    DIVISION_2(3, 2),
    DIVISION_3(4, 3),
    DIVISION_4(5, 4),
    DIVISION_5(6, 5),
    ;

    companion object {
        fun fromEaId(id: Int): ClubDivision? = entries.firstOrNull { it.eaId == id }
    }
}

data class ClubMatchResult(
    val matchId: String?,
    val opponentClubId: String,
    val opponentName: String?,
    val ourGoals: Int,
    val opponentGoals: Int,
    val playedAt: Instant?,
    val details: ClubMatchDetails? = null,
) {
    val score: String get() = "$ourGoals:$opponentGoals"
}

data class CachedClubResults(val results: List<ClubMatchResult>, val staleSince: Instant? = null, val staleError: AppError? = null)

data class ClubMatchDetails(
    val ourTeam: ClubMatchTeamStats?,
    val opponentTeam: ClubMatchTeamStats?,
    val ourPlayers: List<ClubMatchPlayerStats>,
    val opponentPlayers: List<ClubMatchPlayerStats>,
) {
    val hasComparableTeamStats: Boolean
        get() {
            val ours = ourTeam ?: return false
            val theirs = opponentTeam ?: return false
            return (ours.shots != null && theirs.shots != null) ||
                (ours.passesMade != null && theirs.passesMade != null)
        }
}

data class ClubMatchTeamStats(val shots: Int?, val passesMade: Int?)

data class ClubMatchPlayerStats(
    val name: String,
    val position: String?,
    val secondsPlayed: Int?,
    val rating: Double?,
    val goals: Int?,
    val assists: Int?,
    val shots: Int?,
    val passesMade: Int?,
    val passAttempts: Int?,
    val saves: Int?,
    val redCards: Int?,
    val isManOfTheMatch: Boolean,
    val tacklesMade: Int? = null,
    val tackleAttempts: Int? = null,
    val interceptions: Int? = null,
) {
    val tackleSuccessRate: Int? get() = calculateTackleSuccessRate(tacklesMade, tackleAttempts)

    val passSuccessRate: Int?
        get() {
            val completed = passesMade ?: return null
            val attempted = passAttempts ?: return null
            if (attempted <= 0 || completed !in 0..attempted) return null
            return (completed.toDouble() / attempted * 100).roundToInt()
        }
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

data class ClubPlayerStats(
    val playerName: String,
    val matches: Int,
    val goals: Int,
    val assists: Int,
    val passSuccessRate: Int,
    val tackleSuccessRate: Int? = null,
)

internal fun calculateTackleSuccessRate(
    completed: Int?,
    attempted: Int?,
): Int? {
    if (completed == null || attempted == null || attempted <= 0 || completed !in 0..attempted) return null
    return (completed.toDouble() / attempted * 100).roundToInt()
}
