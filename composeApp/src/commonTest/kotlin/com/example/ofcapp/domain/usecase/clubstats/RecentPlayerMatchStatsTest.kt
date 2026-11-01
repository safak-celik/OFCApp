package com.example.ofcapp.domain.usecase.clubstats

import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.domain.model.clubstats.ClubMatchDetails
import com.example.ofcapp.domain.model.clubstats.ClubMatchPlayerStats
import com.example.ofcapp.domain.model.clubstats.ClubMatchResult
import com.example.ofcapp.domain.model.clubstats.ClubPlayerStats
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import com.example.ofcapp.domain.model.clubstats.RecentPlayerMatchStats
import com.example.ofcapp.domain.model.clubstats.RecentPlayerMatchStatsResult
import com.example.ofcapp.domain.model.config.DomainClubDefinition
import com.example.ofcapp.domain.repository.ClubStatsRepository
import com.example.ofcapp.presentation.summary.components.RecentMatchStatMetric
import com.example.ofcapp.presentation.summary.components.RecentMatchStatsChartState
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant

class RecentPlayerMatchStatsTest {
    @Test
    fun mergesAllMatchTypesAndKeepsTheLatestFiveUniqueMatches() = runTest {
        val repository = FakeMatchRepository(
            mapOf(
                ProClubMatchType.LEAGUE to Result.success(listOf(match(1), match(4), match(6))),
                ProClubMatchType.PLAYOFFS to Result.success(listOf(match(2), match(5))),
                ProClubMatchType.FRIENDLIES to Result.success(listOf(match(3), match(6))),
            ),
        )
        val result = LoadRecentPlayerMatchStatsUseCase(repository)(" alex ")
        assertEquals(ProClubMatchType.entries.toSet(), repository.requests.toSet())
        assertEquals(listOf(6, 5, 4, 3, 2), result.matches.map { it.goals })
        assertEquals(listOf(80, 80, 80, 80, 80), result.matches.map { it.passSuccessRate })
        assertTrue(result.errors.isEmpty())
    }

    @Test
    fun retainsAvailableMatchesAndExposesPartialAndCompleteFailures() = runTest {
        val repository = FakeMatchRepository(
            mapOf(
                ProClubMatchType.LEAGUE to Result.success(listOf(match(1))),
                ProClubMatchType.PLAYOFFS to Result.failure(IllegalStateException("EA 403")),
                ProClubMatchType.FRIENDLIES to Result.success(emptyList()),
            ),
        )
        val result = LoadRecentPlayerMatchStatsUseCase(repository)("Alex")
        assertEquals(1, result.matches.size)
        assertEquals(listOf("EA 403"), result.errors)

        val failed = LoadRecentPlayerMatchStatsUseCase(
            FakeMatchRepository(ProClubMatchType.entries.associateWith { Result.failure(IllegalStateException(it.name)) }),
        )("Alex")
        assertTrue(failed.matches.isEmpty())
        assertEquals(3, failed.errors.size)
    }

    @Test
    fun missingPlayerOrMetricIsOmittedWithoutInventingZeroOrUsingOlderMatches() {
        val matches = (1..6).map { index ->
            match(index).let {
                if (index == 6) it.copy(details = null) else it
            }
        }
        val result = mergeRecentPlayerMatchStats("Alex", matches)
        val state = RecentMatchStatsChartState.fromResult(RecentPlayerMatchStatsResult(result, emptyList()))
        assertEquals(5, result.size)
        assertEquals(null, result.first().goals)
        assertEquals(listOf(2.0, 3.0, 4.0, 5.0), state.values)
    }

    @Test
    fun filterUsesChronologicalValuesDynamicCountScaleAndFixedPassRateScale() {
        val state = RecentMatchStatsChartState.fromResult(
            RecentPlayerMatchStatsResult(
                matches = listOf(
                    RecentPlayerMatchStats(null, 5, 3, 92),
                    RecentPlayerMatchStats(null, null, null, null),
                    RecentPlayerMatchStats(null, 2, 0, 54),
                ),
                errors = listOf("EA error"),
            ),
        )
        assertEquals(listOf(2.0, 5.0), state.values)
        assertEquals(-1.0, state.axisMinimum)
        assertEquals(5.0, state.axisMaximum)
        assertEquals(listOf("5", "4", "3", "2", "1", "0", ""), state.axisLabels)
        val assists = state.selectMetric(RecentMatchStatMetric.ASSISTS)
        assertEquals(listOf(0.0, 3.0), assists.values)
        assertEquals(-1.0, assists.axisMinimum)
        assertEquals(3.0, assists.axisMaximum)
        assertEquals("EA error", assists.errorMessage)
        val passes = assists.selectMetric(RecentMatchStatMetric.PASS_SUCCESS_RATE)
        assertEquals(listOf(54.0, 92.0), passes.values)
        assertEquals(0.0, passes.axisMinimum)
        assertEquals(100.0, passes.axisMaximum)
        assertEquals(listOf("100%", "80%", "60%", "40%", "20%", "0%"), passes.axisLabels)
    }

    @Test
    fun zeroAndEmptyValuesKeepADrawableRangeAndUnlabelledMinusOne() {
        val state = RecentMatchStatsChartState.fromResult(
            RecentPlayerMatchStatsResult(listOf(RecentPlayerMatchStats(null, 0, 0, null)), emptyList()),
        )
        assertEquals(listOf(0.0), state.values)
        assertEquals(1.0, state.axisMaximum)
        assertEquals(listOf("1", "0", ""), state.axisLabels)
        assertTrue(state.selectMetric(RecentMatchStatMetric.PASS_SUCCESS_RATE).values.isEmpty())
        assertTrue(RecentMatchStatsChartState().axisMaximum > RecentMatchStatsChartState().axisMinimum)
    }

    private fun match(index: Int) = ClubMatchResult(
        matchId = "match-$index",
        opponentClubId = "opponent",
        opponentName = "Rival",
        ourGoals = index,
        opponentGoals = 0,
        playedAt = Instant.fromEpochSeconds(index.toLong()),
        details = ClubMatchDetails(
            ourTeam = null,
            opponentTeam = null,
            ourPlayers = listOf(
                ClubMatchPlayerStats(
                    name = "Alex",
                    position = null,
                    secondsPlayed = null,
                    rating = null,
                    goals = index,
                    assists = 0,
                    shots = null,
                    passesMade = 8,
                    passAttempts = 10,
                    saves = null,
                    redCards = null,
                    isManOfTheMatch = false,
                ),
            ),
            opponentPlayers = emptyList(),
        ),
    )
}

private class FakeMatchRepository(private val results: Map<ProClubMatchType, Result<List<ClubMatchResult>>>) : ClubStatsRepository {
    val requests = mutableListOf<ProClubMatchType>()

    override suspend fun loadRecentResults(matchType: ProClubMatchType): Result<List<ClubMatchResult>> {
        requests += matchType
        return results.getValue(matchType)
    }

    override suspend fun loadStats(): Result<ClubStats> = error("Not used")

    override suspend fun loadStats(
        club: ClubDefinition,
        matchType: ProClubMatchType,
    ): Result<ClubStats> = error("Not used")

    override suspend fun searchClubs(query: String): Result<List<DomainClubDefinition>> = error("Not used")

    override suspend fun loadRecentResults(
        club: ClubDefinition,
        matchType: ProClubMatchType,
    ): Result<List<ClubMatchResult>> = error("Not used")

    override suspend fun loadPlayerNames(): Result<List<String>> = error("Not used")

    override suspend fun loadPlayerNames(club: ClubDefinition): Result<List<String>> = error("Not used")

    override suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats> = error("Not used")
}
