package com.example.clubsrating.feature.clubstats.presentation.search

import com.example.clubsrating.feature.clubstats.domain.model.ClubDivision
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchResult
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Instant

class ClubComparisonTest {
    @Test
    fun comparesEachMetricInTheRequestedDirection() {
        val first = ClubStats("First", 10, 7, 1, 2, goalsScored = 20, goalsConceded = 15, leaderboardRank = 42)
        val second = ClubStats("Second", 20, 10, 5, 5, goalsScored = 30, goalsConceded = 10, leaderboardRank = 100)
        assertEquals(
            ClubComparison(
                currentDivision = ComparisonWinner.NEITHER,
                bestDivision = ComparisonWinner.NEITHER,
                rank = ComparisonWinner.FIRST,
                winRate = ComparisonWinner.FIRST,
                recentWinRate = ComparisonWinner.NEITHER,
                goalsPerMatch = ComparisonWinner.FIRST,
                concededPerMatch = ComparisonWinner.SECOND,
            ),
            compareClubStats(first, second),
        )
    }

    @Test
    fun missingValuesAndEqualDisplayedValuesDoNotHaveAWinner() {
        val first = ClubStats("First", 100, 50, 20, 30, goalsScored = 101)
        val second = ClubStats("Second", 200, 100, 40, 60, goalsScored = 202, goalsConceded = 10)
        assertEquals(
            ClubComparison(
                currentDivision = ComparisonWinner.NEITHER,
                bestDivision = ComparisonWinner.NEITHER,
                rank = ComparisonWinner.NEITHER,
                winRate = ComparisonWinner.NEITHER,
                recentWinRate = ComparisonWinner.NEITHER,
                goalsPerMatch = ComparisonWinner.NEITHER,
                concededPerMatch = ComparisonWinner.NEITHER,
            ),
            compareClubStats(first, second),
        )
        val empty = ClubStats("Empty", 0, 0, 0, 0)
        val comparison = compareClubStats(first, empty)
        assertEquals(ComparisonWinner.NEITHER, comparison.winRate)
        assertEquals(ComparisonWinner.NEITHER, comparison.goalsPerMatch)
        assertEquals(ComparisonWinner.NEITHER, comparison.concededPerMatch)
    }

    @Test
    fun winRatesWithSameWholePercentageStillCompareAtTwoDecimalPlaces() {
        val first = ClubStats("First", 1_000, 501, 299, 200)
        val second = ClubStats("Second", 1_000, 502, 298, 200)
        val comparison = compareClubStats(first, second)
        assertEquals(ComparisonWinner.SECOND, comparison.winRate)
    }

    @Test
    fun ranksHandleTiesMissingRanksAndReversedWinners() {
        val first = ClubStats("First", 20, 10, 5, 5, leaderboardRank = 100)
        val second = ClubStats("Second", 10, 5, 2, 3, leaderboardRank = 42)
        val comparison = compareClubStats(first, second)
        assertEquals(ComparisonWinner.SECOND, comparison.rank)
        assertEquals(ComparisonWinner.NEITHER, compareClubStats(first, first.copy()).rank)
        assertEquals(ComparisonWinner.FIRST, compareClubStats(first, second.copy(leaderboardRank = null)).rank)
        assertEquals(ComparisonWinner.SECOND, compareClubStats(first.copy(leaderboardRank = null), second).rank)
        assertEquals(
            ComparisonWinner.NEITHER,
            compareClubStats(first.copy(leaderboardRank = null), second.copy(leaderboardRank = null)).rank,
        )
    }

    @Test
    fun divisionsHighlightHigherLeagueIndependentlyAndIgnoreTiesOrMissingValues() {
        val first = ClubStats("First", 1, 1, 0, 0, currentDivision = ClubDivision.ELITE, bestDivision = ClubDivision.DIVISION_2)
        val second = ClubStats("Second", 1, 1, 0, 0, currentDivision = ClubDivision.DIVISION_1, bestDivision = ClubDivision.ELITE)
        assertEquals(ComparisonWinner.FIRST, compareClubStats(first, second).currentDivision)
        assertEquals(ComparisonWinner.SECOND, compareClubStats(first, second).bestDivision)
        assertEquals(ComparisonWinner.SECOND, compareClubStats(second, first).currentDivision)
        assertEquals(ComparisonWinner.FIRST, compareClubStats(second, first).bestDivision)
        assertEquals(ComparisonWinner.NEITHER, compareClubStats(first, first).currentDivision)
        assertEquals(ComparisonWinner.NEITHER, compareClubStats(first, first).bestDivision)
        assertEquals(ComparisonWinner.NEITHER, compareClubStats(first.copy(currentDivision = null), second).currentDivision)
        assertEquals(ComparisonWinner.NEITHER, compareClubStats(first, second.copy(bestDivision = null)).bestDivision)
        ClubDivision.entries.zipWithNext().forEach { (higher, lower) ->
            assertEquals(
                ComparisonWinner.FIRST,
                compareClubStats(first.copy(currentDivision = higher), second.copy(currentDivision = lower)).currentDivision,
            )
        }
    }

    @Test
    fun recentWinRateUsesLatestFiveDistinctMatchesAndAvailableMatchCount() {
        fun match(
            id: Int,
            goals: Int,
            conceded: Int,
        ) = ClubMatchResult("$id", "opponent", null, goals, conceded, Instant.fromEpochSeconds(id.toLong()))
        val matches = listOf(
            match(1, 5, 0),
            match(6, 2, 1),
            match(5, 1, 1),
            match(4, 0, 1),
            match(3, 3, 1),
            match(2, 1, 0),
            match(6, 2, 1),
        )
        assertEquals(60.0, recentWinRate(matches))
        assertEquals(50.0, recentWinRate(listOf(match(1, 1, 0), match(2, 0, 0))))
        assertEquals(0.0, recentWinRate(listOf(match(1, 0, 0))))
        assertNull(recentWinRate(emptyList()))
        assertNull(recentWinRate(matches.mapIndexed { index, match -> if (index == 0) match.copy(playedAt = null) else match }))
    }

    @Test
    fun recentWinRateHighlightsHigherAvailableRateAndNotTies() {
        val stats = ClubStats("Team", 1, 1, 0, 0)
        assertEquals(ComparisonWinner.FIRST, compareClubStats(stats, stats, 60.0, 40.0).recentWinRate)
        assertEquals(ComparisonWinner.SECOND, compareClubStats(stats, stats, 40.0, 60.0).recentWinRate)
        assertEquals(ComparisonWinner.NEITHER, compareClubStats(stats, stats, 40.0, 40.0).recentWinRate)
        assertEquals(ComparisonWinner.NEITHER, compareClubStats(stats, stats, 40.0, null).recentWinRate)
    }

    @Test
    fun concededPerMatchUsesLowerAverageAndHandlesMissingValuesAndRoundedTies() {
        val first = ClubStats("First", 10, 5, 2, 3, goalsConceded = 10)
        val second = ClubStats("Second", 20, 10, 4, 6, goalsConceded = 24)
        assertEquals(1.0, first.averageGoalsConcededPerMatch)
        assertEquals(1.2, second.averageGoalsConcededPerMatch)
        assertEquals(ComparisonWinner.FIRST, compareClubStats(first, second).concededPerMatch)
        assertEquals(ComparisonWinner.SECOND, compareClubStats(second, first).concededPerMatch)
        assertEquals(ComparisonWinner.NEITHER, compareClubStats(first, second.copy(goalsConceded = 20)).concededPerMatch)
        assertEquals(ComparisonWinner.NEITHER, compareClubStats(first, second.copy(goalsConceded = null)).concededPerMatch)
        assertEquals(ComparisonWinner.NEITHER, compareClubStats(first.copy(totalMatches = 0), second).concededPerMatch)
        val nearlyEqual = ClubStats("Third", 1_000, 500, 200, 300, goalsConceded = 1_004)
        assertEquals(ComparisonWinner.NEITHER, compareClubStats(first, nearlyEqual).concededPerMatch)
    }

    @Test
    fun theLeadsOfEachClubAreCounted() {
        val comparison = ClubComparison(
            currentDivision = ComparisonWinner.FIRST,
            bestDivision = ComparisonWinner.NEITHER,
            rank = ComparisonWinner.FIRST,
            winRate = ComparisonWinner.SECOND,
            recentWinRate = ComparisonWinner.FIRST,
            goalsPerMatch = ComparisonWinner.SECOND,
            concededPerMatch = ComparisonWinner.NEITHER,
        )

        assertEquals(3, comparison.firstLeads)
        assertEquals(2, comparison.secondLeads)
    }
}
