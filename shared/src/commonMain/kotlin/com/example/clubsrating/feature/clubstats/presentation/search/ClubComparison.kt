package com.example.clubsrating.feature.clubstats.presentation.search

import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchResult
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import kotlin.math.roundToLong

internal enum class ComparisonWinner { FIRST, SECOND, NEITHER }

internal data class ClubComparison(
    val currentDivision: ComparisonWinner,
    val bestDivision: ComparisonWinner,
    val rank: ComparisonWinner,
    val winRate: ComparisonWinner,
    val recentWinRate: ComparisonWinner,
    val goalsPerMatch: ComparisonWinner,
    val concededPerMatch: ComparisonWinner,
) {
    private val categories get() = listOf(currentDivision, bestDivision, rank, winRate, recentWinRate, goalsPerMatch, concededPerMatch)

    /** In how many categories the first club leads. */
    val firstLeads: Int get() = categories.count { it == ComparisonWinner.FIRST }

    /** In how many categories the second club leads. */
    val secondLeads: Int get() = categories.count { it == ComparisonWinner.SECOND }
}

internal fun compareClubStats(
    first: ClubStats,
    second: ClubStats,
    firstRecentWinRate: Double? = null,
    secondRecentWinRate: Double? = null,
): ClubComparison = ClubComparison(
    currentDivision = compareValues(first.currentDivision?.eaId, second.currentDivision?.eaId, lowerIsBetter = true),
    bestDivision = compareValues(first.bestDivision?.eaId, second.bestDivision?.eaId, lowerIsBetter = true),
    rank = when {
        first.leaderboardRank != null && second.leaderboardRank == null -> ComparisonWinner.FIRST
        first.leaderboardRank == null && second.leaderboardRank != null -> ComparisonWinner.SECOND
        else -> compareValues(first.leaderboardRank, second.leaderboardRank, lowerIsBetter = true)
    },
    winRate = compareValues(
        comparisonWinRate(first)?.let { (it * 100).roundToLong() },
        comparisonWinRate(second)?.let { (it * 100).roundToLong() },
    ),
    recentWinRate = compareValues(
        firstRecentWinRate?.let { (it * 100).roundToLong() },
        secondRecentWinRate?.let { (it * 100).roundToLong() },
    ),
    goalsPerMatch = compareValues(
        first.averageGoalsPerMatch?.let { (it * 100).roundToLong() },
        second.averageGoalsPerMatch?.let { (it * 100).roundToLong() },
    ),
    concededPerMatch = compareValues(
        first.averageGoalsConcededPerMatch?.let { (it * 100).roundToLong() },
        second.averageGoalsConcededPerMatch?.let { (it * 100).roundToLong() },
        lowerIsBetter = true,
    ),
)

internal fun comparisonWinRate(stats: ClubStats): Double? = if (stats.totalMatches > 0) stats.wins.toDouble() * 100 / stats.totalMatches else null

internal fun recentWinRate(results: List<ClubMatchResult>): Double? {
    val distinct = results.distinctBy { match ->
        match.matchId?.takeIf { it.isNotBlank() } ?: "${match.playedAt}-${match.opponentClubId}-${match.score}"
    }
    if (distinct.isEmpty() || (distinct.size > 5 && distinct.any { it.playedAt == null })) return null
    val recent = distinct.sortedByDescending { it.playedAt }.take(5)
    return recent.count { it.ourGoals > it.opponentGoals }.toDouble() * 100 / recent.size
}

private fun <T : Comparable<T>> compareValues(
    first: T?,
    second: T?,
    lowerIsBetter: Boolean = false,
): ComparisonWinner {
    if (first == null || second == null) return ComparisonWinner.NEITHER
    val comparison = first.compareTo(second)
    return when {
        comparison == 0 -> ComparisonWinner.NEITHER
        (comparison < 0) == lowerIsBetter -> ComparisonWinner.FIRST
        else -> ComparisonWinner.SECOND
    }
}
