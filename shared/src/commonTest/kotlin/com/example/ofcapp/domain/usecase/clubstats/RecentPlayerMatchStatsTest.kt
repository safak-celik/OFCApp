package com.example.ofcapp.domain.usecase.clubstats

import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.data.repository.clubstats.FallbackPlayerMatchHistoryRepository
import com.example.ofcapp.domain.model.clubstats.ClubMatchDetails
import com.example.ofcapp.domain.model.clubstats.ClubMatchPlayerStats
import com.example.ofcapp.domain.model.clubstats.ClubMatchResult
import com.example.ofcapp.domain.model.clubstats.ClubPlayerStats
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import com.example.ofcapp.domain.model.clubstats.RecentPlayerMatchStats
import com.example.ofcapp.domain.model.clubstats.RecentPlayerMatchStatsResult
import com.example.ofcapp.domain.model.clubstats.mergeRecentPlayerMatchStats
import com.example.ofcapp.domain.model.config.DomainClubDefinition
import com.example.ofcapp.domain.repository.ClubStatsRepository
import com.example.ofcapp.presentation.summary.components.RecentMatchStatMetric
import com.example.ofcapp.presentation.summary.components.RecentMatchStatsChartState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class RecentPlayerMatchStatsTest {
    @Test
    fun chartRequiresAtLeastTwoAvailableValuesForTheSelectedMetric() {
        assertFalse(RecentMatchStatsChartState().hasEnoughDataPoints)
        val oneMatch = RecentMatchStatsChartState.fromResult(
            RecentPlayerMatchStatsResult(listOf(RecentPlayerMatchStats(null, 0, 0, 80)), emptyList()),
        )
        RecentMatchStatMetric.entries.forEach { metric ->
            assertFalse(oneMatch.selectMetric(metric).hasEnoughDataPoints)
        }
        val twoMatches = RecentMatchStatsChartState.fromResult(
            RecentPlayerMatchStatsResult(
                listOf(
                    RecentPlayerMatchStats(null, 0, 0, 80),
                    RecentPlayerMatchStats(null, 0, null, null),
                ),
                emptyList(),
            ),
        )
        assertTrue(twoMatches.hasEnoughDataPoints)
        assertFalse(twoMatches.selectMetric(RecentMatchStatMetric.ASSISTS).hasEnoughDataPoints)
        assertFalse(twoMatches.selectMetric(RecentMatchStatMetric.PASS_SUCCESS_RATE).hasEnoughDataPoints)
        assertTrue(twoMatches.selectMetric(RecentMatchStatMetric.ASSISTS).selectMetric(RecentMatchStatMetric.GOALS).hasEnoughDataPoints)
    }

    @Test
    fun eaFallbackRequestsTenAndShowsTenPointsForEveryAvailableMetric() = runTest {
        val ea = FakeMatchRepository(
            mapOf(
                ProClubMatchType.LEAGUE to Result.success((12 downTo 1).map { match(it) }),
                ProClubMatchType.PLAYOFFS to Result.success(emptyList()),
                ProClubMatchType.FRIENDLIES to Result.success(emptyList()),
            ),
        )
        val repository = FallbackPlayerMatchHistoryRepository(
            { RecentPlayerMatchStatsResult(emptyList(), emptyList()) },
            ea,
        )
        val result = LoadRecentPlayerMatchStatsUseCase(repository)("Alex")
        assertEquals(listOf(10, 10, 10), ea.requestedLimits)
        assertEquals((12 downTo 3).toList(), result.matches.map { it.goals })
        val state = RecentMatchStatsChartState.fromResult(result)
        assertEquals((3..12).map { it.toDouble() }, state.values)
        assertEquals(List(10) { 0.0 }, state.selectMetric(RecentMatchStatMetric.ASSISTS).values)
        assertEquals(List(10) { 80.0 }, state.selectMetric(RecentMatchStatMetric.PASS_SUCCESS_RATE).values)
        assertEquals(List(5) { 7.5 }, state.selectMetric(RecentMatchStatMetric.EA_RATING).values)
    }

    @Test
    fun archiveSuppliesTenPointsAndLoadsMissingRecentEaRatings() = runTest {
        val appearances = (10 downTo 1).map { index ->
            RecentPlayerMatchStats(Instant.fromEpochSeconds(index.toLong()), index, index % 3, 70 + index, 8.0)
        }
        val ea = FakeMatchRepository(
            results = ProClubMatchType.entries.associateWith { Result.success(emptyList()) },
        )
        var archive = RecentPlayerMatchStatsResult(appearances, emptyList())
        val repository = FallbackPlayerMatchHistoryRepository({ archive }, ea)
        val state = RecentMatchStatsChartState.fromResult(LoadRecentPlayerMatchStatsUseCase(repository)("Alex"))
        assertEquals((1..10).map { it.toDouble() }, state.values)
        assertEquals((1..10).map { (it % 3).toDouble() }, state.selectMetric(RecentMatchStatMetric.ASSISTS).values)
        assertEquals((71..80).map { it.toDouble() }, state.selectMetric(RecentMatchStatMetric.PASS_SUCCESS_RATE).values)
        archive = archive.copy(matches = appearances.take(3))
        val shorter = RecentMatchStatsChartState.fromResult(repository.loadRecentMatches("Alex"))
        RecentMatchStatMetric.entries.forEach { metric -> assertEquals(3, shorter.selectMetric(metric).values.size) }
        assertEquals(ProClubMatchType.entries.toSet(), ea.requests.toSet())
        assertEquals(List(3) { 10 }, ea.requestedLimits)
    }

    @Test
    fun fullArchiveIsEnrichedWithEaRatingsForItsFiveNewestMatches() = runTest {
        val archiveMatches = (10 downTo 1).map { index ->
            RecentPlayerMatchStats(Instant.fromEpochSeconds(index.toLong()), index, index % 3, 70 + index)
        }
        val ea = FakeMatchRepository(
            results = mapOf(
                ProClubMatchType.LEAGUE to Result.success((10 downTo 6).map(::match)),
                ProClubMatchType.PLAYOFFS to Result.success(emptyList()),
                ProClubMatchType.FRIENDLIES to Result.success(emptyList()),
            ),
        )
        val repository = FallbackPlayerMatchHistoryRepository(
            { RecentPlayerMatchStatsResult(archiveMatches, emptyList()) },
            ea,
        )

        val result = repository.loadRecentMatches("Alex")
        val ratingChart = RecentMatchStatsChartState.fromResult(result, RecentMatchStatMetric.EA_RATING)

        assertEquals(10, result.matches.size)
        assertEquals(List(5) { 7.5 }, result.matches.take(5).map { it.eaRating })
        assertTrue(result.matches.drop(5).all { it.eaRating == null })
        assertEquals(List(5) { 7.5 }, ratingChart.values)
        assertEquals(List(3) { 10 }, ea.requestedLimits)
    }

    @Test
    fun emptyArchiveUsesEaUntilTheFirstImport() = runTest {
        val ea = FakeMatchRepository(ProClubMatchType.entries.associateWith { Result.success(listOf(match(1))) })
        val repository = FallbackPlayerMatchHistoryRepository(
            { RecentPlayerMatchStatsResult(emptyList(), emptyList()) },
            ea,
        )
        val result = LoadRecentPlayerMatchStatsUseCase(repository)("Alex")
        assertEquals(listOf(1), result.matches.map { it.goals })
        assertEquals(ProClubMatchType.entries.toSet(), ea.requests.toSet())
        assertTrue(result.errors.isEmpty())
    }

    @Test
    fun searchedClubHistoryUsesTheRequestedClubInsteadOfTheActiveArchive() = runTest {
        val searchedClub = ClubDefinition("search", "900", "common-gen4", "Search FC")
        val ea = FakeMatchRepository(
            results = emptyMap(),
            clubResults = mapOf(ProClubMatchType.LEAGUE to Result.success(listOf(match(7)))),
        )
        var archiveCalls = 0
        val repository = FallbackPlayerMatchHistoryRepository(
            archiveRepository = {
                archiveCalls++
                RecentPlayerMatchStatsResult(emptyList(), emptyList())
            },
            clubStatsRepository = ea,
        )

        val result = LoadRecentPlayerMatchStatsUseCase(repository)(searchedClub, "Alex")

        assertEquals(0, archiveCalls)
        assertEquals(ProClubMatchType.entries.map { searchedClub to it }.toSet(), ea.clubRequests.toSet())
        assertEquals(listOf(7), result.matches.map { it.goals })
    }

    @Test
    fun unavailableArchiveFallsBackWithoutHidingArchiveOrEaErrors() = runTest {
        val ea = FakeMatchRepository(
            mapOf(
                ProClubMatchType.LEAGUE to Result.success(listOf(match(1))),
                ProClubMatchType.PLAYOFFS to Result.failure(IllegalStateException("EA 403")),
                ProClubMatchType.FRIENDLIES to Result.success(emptyList()),
            ),
        )
        val repository = FallbackPlayerMatchHistoryRepository(
            { RecentPlayerMatchStatsResult(emptyList(), listOf("Archive unavailable")) },
            ea,
        )
        val result = repository.loadRecentMatches("Alex")
        assertEquals(listOf(1), result.matches.map { it.goals })
        assertEquals(listOf("Archive unavailable", "EA 403"), result.errors)
    }

    @Test
    fun nonEmptyArchiveIsPreservedWhenEaHasNoRecentMatchesForThePlayer() = runTest {
        val archive = RecentPlayerMatchStatsResult(listOf(RecentPlayerMatchStats(Instant.fromEpochSeconds(1), 0, 0, 80)), emptyList())
        val ea = FakeMatchRepository(ProClubMatchType.entries.associateWith { Result.success(emptyList()) })
        val repository = FallbackPlayerMatchHistoryRepository({ archive }, ea)
        assertEquals(archive, repository.loadRecentMatches("Alex"))
        assertEquals(ProClubMatchType.entries.toSet(), ea.requests.toSet())
    }

    @Test
    fun bothSourcesWithoutPersonalAppearancesLeaveTheChartEmpty() = runTest {
        val ea = FakeMatchRepository(ProClubMatchType.entries.associateWith { Result.success(listOf(match(1))) })
        val repository = FallbackPlayerMatchHistoryRepository(
            { RecentPlayerMatchStatsResult(emptyList(), emptyList()) },
            ea,
        )
        val result = repository.loadRecentMatches("Absent player")
        assertTrue(result.matches.isEmpty())
        assertTrue(RecentMatchStatsChartState.fromResult(result).values.isEmpty())
    }

    @Test
    fun cancelledArchiveLoadDoesNotStartFallbackRequests() = runTest {
        val ea = FakeMatchRepository(emptyMap())
        val repository = FallbackPlayerMatchHistoryRepository({ throw CancellationException() }, ea)
        assertFailsWith<CancellationException> { repository.loadRecentMatches("Alex") }
        assertTrue(ea.requests.isEmpty())
    }

    @Test
    fun mergesAllMatchTypesAndKeepsTheLatestTenUniqueAppearances() = runTest {
        val repository = FakeMatchRepository(
            mapOf(
                ProClubMatchType.LEAGUE to Result.success(listOf(match(1), match(4), match(6))),
                ProClubMatchType.PLAYOFFS to Result.success(listOf(match(2), match(5))),
                ProClubMatchType.FRIENDLIES to Result.success(listOf(match(3), match(6))),
            ),
        )
        val results = ProClubMatchType.entries.flatMap { repository.loadRecentResults(it).getOrThrow() }
        val result = mergeRecentPlayerMatchStats(" alex ", results)
        assertEquals(ProClubMatchType.entries.toSet(), repository.requests.toSet())
        assertEquals(listOf(6, 5, 4, 3, 2, 1), result.map { it.goals })
        assertTrue(result.all { it.passSuccessRate == 80 })
        assertTrue(result.all { it.eaRating == 7.5 })
        assertEquals((20 downTo 11).toList(), mergeRecentPlayerMatchStats("Alex", (1..20).map { match(it) }).map { it.goals })
    }

    @Test
    fun loadsPersonalArchiveAndPropagatesFailuresWithoutQueryingRecentTeamGames() = runTest {
        val expected = RecentPlayerMatchStatsResult(listOf(RecentPlayerMatchStats(null, 0, 2, 80)), emptyList())
        var requestedPlayer = ""
        val useCase = LoadRecentPlayerMatchStatsUseCase {
            requestedPlayer = it
            expected
        }
        assertEquals(expected, useCase("Alex"))
        assertEquals("Alex", requestedPlayer)
        val failure = RecentPlayerMatchStatsResult(emptyList(), listOf("Archive unavailable"))
        assertEquals(failure, LoadRecentPlayerMatchStatsUseCase { failure }("Alex"))
    }

    @Test
    fun absenceDoesNotDisplaceOlderPersonalAppearancesOrInventZero() {
        val matches = (1..20).map { index ->
            match(index).let {
                if (index > 5) it.copy(details = null) else it
            }
        }
        val result = mergeRecentPlayerMatchStats("Alex", matches)
        val state = RecentMatchStatsChartState.fromResult(RecentPlayerMatchStatsResult(result, emptyList()))
        assertEquals(5, result.size)
        assertEquals(5, result.first().goals)
        assertEquals(listOf(1.0, 2.0, 3.0, 4.0, 5.0), state.values)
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
        assertEquals(-0.1, state.axisMinimum)
        assertEquals(5.1, state.axisMaximum)
        assertEquals(listOf("5", "4", "3", "2", "1", "0"), state.axisLabels)
        assertEquals(listOf(5.0, 4.0, 3.0, 2.0, 1.0, 0.0), state.axisTickValues)
        val assists = state.selectMetric(RecentMatchStatMetric.ASSISTS)
        assertEquals(listOf(0.0, 3.0), assists.values)
        assertEquals(-0.1, assists.axisMinimum)
        assertEquals(listOf(3.0, 2.0, 1.0, 0.0), assists.axisTickValues)
        assertEquals(3.1, assists.axisMaximum)
        assertEquals("EA error", assists.errorMessage)
        val passes = assists.selectMetric(RecentMatchStatMetric.PASS_SUCCESS_RATE)
        assertEquals(listOf(54.0, 92.0), passes.values)
        assertEquals(0.0, passes.axisMinimum)
        assertEquals(100.0, passes.axisMaximum)
        assertEquals(listOf(100.0, 80.0, 60.0, 40.0, 20.0, 0.0), passes.axisTickValues)
        assertEquals(listOf("100%", "80%", "60%", "40%", "20%", "0%"), passes.axisLabels)
    }

    @Test
    fun eaRatingFilterShowsTheFiveMostRecentRatingsOnAFixedTenPointScale() {
        val matches = (10 downTo 1).map { index ->
            RecentPlayerMatchStats(
                playedAt = Instant.fromEpochSeconds(index.toLong()),
                goals = index,
                assists = null,
                passSuccessRate = null,
                eaRating = index.toDouble(),
            )
        }

        val state = RecentMatchStatsChartState.fromResult(
            RecentPlayerMatchStatsResult(matches, emptyList()),
            RecentMatchStatMetric.EA_RATING,
        )

        assertEquals((6..10).map { it.toDouble() }, state.values)
        assertEquals(0.0, state.axisMinimum)
        assertEquals(10.0, state.axisMaximum)
        assertEquals(listOf(10.0, 8.0, 6.0, 4.0, 2.0, 0.0), state.axisTickValues)
        assertEquals(listOf("10", "8", "6", "4", "2", "0"), state.axisLabels)
    }

    @Test
    fun zeroAndEmptyValuesKeepEqualUnlabelledPaddingAboveAndBelowZero() {
        val state = RecentMatchStatsChartState.fromResult(
            RecentPlayerMatchStatsResult(listOf(RecentPlayerMatchStats(null, 0, 0, null)), emptyList()),
        )
        assertEquals(listOf(0.0), state.values)
        assertEquals(0.1, state.axisMaximum)
        assertEquals(listOf("0"), state.axisLabels)
        assertEquals(-0.1, state.axisMinimum)
        assertEquals(listOf(0.0), state.axisTickValues)
        assertTrue(state.selectMetric(RecentMatchStatMetric.PASS_SUCCESS_RATE).values.isEmpty())
        assertTrue(RecentMatchStatsChartState().axisMaximum > RecentMatchStatsChartState().axisMinimum)
    }

    @Test
    fun countChartsHaveEqualPointOnePaddingWithoutTicksAtTheBounds() {
        listOf(0, 1, 5, 10).forEach { maximum ->
            val state = RecentMatchStatsChartState.fromResult(
                RecentPlayerMatchStatsResult(listOf(RecentPlayerMatchStats(null, maximum, maximum, null)), emptyList()),
            )
            listOf(state, state.selectMetric(RecentMatchStatMetric.ASSISTS)).forEach { chart ->
                assertEquals(0.1, -chart.axisMinimum, 0.000001)
                assertEquals(0.1, chart.axisMaximum - maximum, 0.000001)
                assertEquals(maximum.toDouble(), chart.axisTickValues.first())
                assertEquals(0.0, chart.axisTickValues.last())
                val range = chart.axisMaximum - chart.axisMinimum
                assertEquals(
                    (0.0 - chart.axisMinimum) / range,
                    (chart.axisMaximum - maximum) / range,
                    0.000001,
                )
            }
        }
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
                    rating = 7.5,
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

private class FakeMatchRepository(
    private val results: Map<ProClubMatchType, Result<List<ClubMatchResult>>>,
    private val clubResults: Map<ProClubMatchType, Result<List<ClubMatchResult>>> = emptyMap(),
) : ClubStatsRepository {
    val requests = mutableListOf<ProClubMatchType>()
    val requestedLimits = mutableListOf<Int>()
    val clubRequests = mutableListOf<Pair<ClubDefinition, ProClubMatchType>>()

    override suspend fun loadRecentResults(
        matchType: ProClubMatchType,
        maxResults: Int,
    ): Result<List<ClubMatchResult>> {
        requests += matchType
        requestedLimits += maxResults
        return results.getValue(matchType).map { it.take(maxResults) }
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
        maxResults: Int,
    ): Result<List<ClubMatchResult>> {
        clubRequests += club to matchType
        return clubResults[matchType]?.map { it.take(maxResults) } ?: Result.success(emptyList())
    }

    override suspend fun loadPlayerNames(): Result<List<String>> = error("Not used")

    override suspend fun loadPlayerNames(club: ClubDefinition): Result<List<String>> = error("Not used")

    override suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats> = error("Not used")
}
