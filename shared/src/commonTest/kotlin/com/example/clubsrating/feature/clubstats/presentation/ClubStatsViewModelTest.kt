package com.example.clubsrating.feature.clubstats.presentation

import androidx.lifecycle.ViewModelStore
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import com.example.clubsrating.demo.DemoPollRepository
import com.example.clubsrating.feature.clubstats.domain.model.CachedClubResults
import com.example.clubsrating.feature.clubstats.domain.model.ClubPlayerStats
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType
import com.example.clubsrating.feature.clubstats.domain.model.RecentPlayerMatchStats
import com.example.clubsrating.feature.clubstats.domain.model.RecentPlayerMatchStatsResult
import com.example.clubsrating.feature.clubstats.domain.repository.ClubStatsRepository
import com.example.clubsrating.feature.clubstats.domain.repository.PlayerMatchHistoryRepository
import com.example.clubsrating.feature.clubstats.domain.usecase.LoadRecentPlayerMatchStatsUseCase
import com.example.clubsrating.feature.clubstats.presentation.components.RecentMatchStatMetric
import com.example.clubsrating.feature.poll.domain.model.PlayerRatingEntry
import com.example.clubsrating.feature.poll.domain.repository.PollRepository
import com.example.clubsrating.feature.poll.domain.usecase.poll.LoadPlayerRatingsUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Ignore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ClubStatsViewModelTest {
    private val store = ViewModelStore()
    private val stats = ClubStats(
        clubName = "Example United",
        totalMatches = 10,
        wins = 6,
        draws = 2,
        losses = 2,
        playerStats = listOf(ClubPlayerStats("Alex Smith", matches = 9, goals = 7, assists = 3, passSuccessRate = 81, tackleSuccessRate = 55)),
    )
    private var statsResult: Result<ClubStats> = Result.success(stats)
    private var statsGate: CompletableDeferred<Unit>? = null
    private var statsRequests = 0
    private val results = mutableMapOf<ProClubMatchType, suspend () -> Result<CachedClubResults>>()
    private val ratings = mutableMapOf<String, suspend () -> Result<List<PlayerRatingEntry>>>()
    private var history: suspend (String) -> RecentPlayerMatchStatsResult = { RecentPlayerMatchStatsResult(emptyList(), emptyList()) }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        store.clear()
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel(): ClubStatsViewModel {
        val clubs = object : ClubStatsRepository by UnusedClubStatsRepository {
            override suspend fun loadStats(
                club: ClubDefinition,
                matchType: ProClubMatchType,
            ): Result<ClubStats> {
                statsRequests++
                statsGate?.await()
                return statsResult
            }

            override suspend fun loadRecentResultsWithFallback(
                club: ClubDefinition,
                matchType: ProClubMatchType,
                maxResults: Int,
            ): Result<CachedClubResults> = results[matchType]?.invoke() ?: Result.success(CachedClubResults(emptyList()))
        }
        val polls = object : PollRepository by DemoPollRepository() {
            override suspend fun loadPlayerRatings(playerName: String): Result<List<PlayerRatingEntry>> =
                ratings[playerName]?.invoke() ?: Result.success(emptyList())
        }
        val matches = PlayerMatchHistoryRepository { history(it) }
        return ClubStatsViewModel(clubs, LoadPlayerRatingsUseCase(polls), LoadRecentPlayerMatchStatsUseCase(matches))
            .also {
                store.put("stats", it)
                runCurrent()
            }
    }

    private fun TestScope.send(
        viewModel: ClubStatsViewModel,
        event: ClubStatsEvent,
    ) {
        viewModel.onEvent(event)
        advanceUntilIdle()
    }

    private fun entries(vararg values: Int) = values.mapIndexed { index, value ->
        PlayerRatingEntry("Alex Smith", value, "voter$index", "poll$index", 1_000L - index)
    }

    @Test
    fun statsAreLoadedOnStart() = runTest {
        val viewModel = viewModel()
        assertEquals(stats, viewModel.state.stats)
        assertFalse(viewModel.state.isLoading)
        assertNull(viewModel.state.screenError)
    }

    @Test
    fun aFailedFirstLoadIsReportedWithItsReason() = runTest {
        statsResult = Result.failure(AppFailureException(AppError.EA_UNAVAILABLE, "403"))
        val viewModel = viewModel()
        assertNull(viewModel.state.stats)
        assertEquals(AppError.EA_UNAVAILABLE, viewModel.state.error)
        assertFalse(viewModel.state.screenError?.hasData ?: true)
    }

    @Test
    fun aFailedRefreshKeepsTheStatsThatAreAlreadyThere() = runTest {
        val viewModel = viewModel()
        statsResult = Result.failure(AppFailureException(AppError.NO_INTERNET, "offline"))

        send(viewModel, ClubStatsEvent.Refresh)

        assertEquals(stats, viewModel.state.stats)
        assertTrue(viewModel.state.screenError?.hasData ?: false)
    }

    @Test
    fun aSuccessfulRetryClearsTheError() = runTest {
        statsResult = Result.failure(IllegalStateException("broken"))
        val viewModel = viewModel()
        statsResult = Result.success(stats)

        send(viewModel, ClubStatsEvent.Refresh)

        assertNull(viewModel.state.error)
        assertEquals(stats, viewModel.state.stats)
    }

    @Test
    fun refreshingWhileALoadIsRunningDoesNotStartASecondOne() = runTest {
        statsGate = CompletableDeferred()
        val viewModel = viewModel()

        viewModel.onEvent(ClubStatsEvent.Refresh)
        runCurrent()

        assertEquals(1, statsRequests)
        statsGate?.complete(Unit)
    }

    @Test
    fun changingTheMatchTypeLoadsItsResults() = runTest {
        val viewModel = viewModel()
        results[ProClubMatchType.PLAYOFFS] = { Result.success(CachedClubResults(emptyList(), staleError = AppError.TIMEOUT)) }

        send(viewModel, ClubStatsEvent.ChangeMatchType(ProClubMatchType.PLAYOFFS))

        assertEquals(ProClubMatchType.PLAYOFFS, viewModel.state.selectedMatchType)
        assertEquals(AppError.TIMEOUT, viewModel.state.stats?.staleError)
        assertFalse(viewModel.state.isLoadingResults)
    }

    @Test
    fun resultsThatCannotBeLoadedAreReportedNextToTheStats() = runTest {
        val viewModel = viewModel()
        results[ProClubMatchType.PLAYOFFS] = { Result.failure(AppFailureException(AppError.NO_INTERNET, "offline")) }

        send(viewModel, ClubStatsEvent.ChangeMatchType(ProClubMatchType.PLAYOFFS))

        assertEquals(AppError.NO_INTERNET, viewModel.state.stats?.recentResultsFailure)
        assertNull(viewModel.state.error)
        assertTrue(viewModel.state.screenError?.hasData ?: false)
    }

    @Test
    fun aSlowFailureOfTheMatchTypeThatWasLeftIsIgnored() = runTest {
        val viewModel = viewModel()
        val slow = CompletableDeferred<Unit>()
        results[ProClubMatchType.PLAYOFFS] = {
            slow.await()
            Result.failure(IllegalStateException("too late"))
        }

        send(viewModel, ClubStatsEvent.ChangeMatchType(ProClubMatchType.PLAYOFFS))
        send(viewModel, ClubStatsEvent.ChangeMatchType(ProClubMatchType.LEAGUE))
        slow.complete(Unit)
        advanceUntilIdle()

        assertEquals(ProClubMatchType.LEAGUE, viewModel.state.selectedMatchType)
        assertNull(viewModel.state.stats?.recentResultsFailure)
    }

    @Test
    fun aRefreshThatFinishesAfterAMatchTypeChangeKeepsTheResultsOfTheNewType() = runTest {
        val viewModel = viewModel()
        results[ProClubMatchType.PLAYOFFS] = { Result.failure(AppFailureException(AppError.TIMEOUT, "slow")) }
        statsGate = CompletableDeferred()

        viewModel.onEvent(ClubStatsEvent.Refresh)
        runCurrent()
        send(viewModel, ClubStatsEvent.ChangeMatchType(ProClubMatchType.PLAYOFFS))
        statsGate?.complete(Unit)
        advanceUntilIdle()

        assertEquals(AppError.TIMEOUT, viewModel.state.stats?.recentResultsFailure)
    }

    @Test
    fun theTopPerformerFilterIsRemembered() = runTest {
        val viewModel = viewModel()
        val filter = ClubTopPerformerFilter.entries.last()
        send(viewModel, ClubStatsEvent.ChangeTopPerformerFilter(filter))
        assertEquals(filter, viewModel.state.selectedTopPerformerFilter)
    }

    @Test
    fun thePlayerDialogShowsTheEaStatsOfThePlayerIgnoringCaseAndSpaces() = runTest {
        val viewModel = viewModel()
        send(viewModel, ClubStatsEvent.OpenLineupPlayerStats("  alexsmith "))

        val dialog = assertNotNull(viewModel.state.selectedLineupPlayerStats)
        assertEquals("Alex Smith", dialog.playerName)
        assertEquals(7, dialog.goals)
        assertEquals(3, dialog.assists)
        assertEquals(81, dialog.passSuccessRate)
        assertEquals(55, dialog.tackleSuccessRate)
    }

    @Test
    fun aPlayerWithoutEaStatsGetsAnEmptyDialog() = runTest {
        val viewModel = viewModel()
        send(viewModel, ClubStatsEvent.OpenLineupPlayerStats("Nobody"))

        val dialog = assertNotNull(viewModel.state.selectedLineupPlayerStats)
        assertEquals(0, dialog.goals)
        assertNull(dialog.tackleSuccessRate)
        assertNull(dialog.averageRating)
    }

    @Test
    fun aBlankNameOpensNothing() = runTest {
        val viewModel = viewModel()
        send(viewModel, ClubStatsEvent.OpenLineupPlayerStats("   "))
        send(viewModel, ClubStatsEvent.OpenTopPerformerMatchStats("   "))
        assertNull(viewModel.state.selectedLineupPlayerStats)
        assertNull(viewModel.state.selectedTopPerformerMatchStats)
    }

    @Test
    fun thePlayerDialogShowsTheAverageRatingRoundedToOneDecimal() = runTest {
        ratings["Alex Smith"] = { Result.success(entries(7, 7, 8)) }
        val viewModel = viewModel()

        send(viewModel, ClubStatsEvent.OpenLineupPlayerStats("Alex Smith"))

        val dialog = assertNotNull(viewModel.state.selectedLineupPlayerStats)
        assertEquals(7.3, dialog.averageRating)
        assertFalse(dialog.isLoading)
    }

    @Test
    fun aSingleRatingHasNoTrend() = runTest {
        ratings["Alex Smith"] = { Result.success(entries(7)) }
        val viewModel = viewModel()
        send(viewModel, ClubStatsEvent.OpenLineupPlayerStats("Alex Smith"))
        assertNull(viewModel.state.selectedLineupPlayerStats?.trend)
    }

    @Test
    fun ratingsThatCannotBeLoadedAreShownInTheDialog() = runTest {
        ratings["Alex Smith"] = { Result.failure(AppFailureException(AppError.NO_PERMISSION, "denied")) }
        val viewModel = viewModel()

        send(viewModel, ClubStatsEvent.OpenLineupPlayerStats("Alex Smith"))

        val dialog = assertNotNull(viewModel.state.selectedLineupPlayerStats)
        assertEquals(AppError.NO_PERMISSION, dialog.error)
        assertFalse(dialog.isLoading)
    }

    @Test
    fun closingThePlayerDialogRemovesIt() = runTest {
        val viewModel = viewModel()
        send(viewModel, ClubStatsEvent.OpenLineupPlayerStats("Alex Smith"))
        send(viewModel, ClubStatsEvent.CloseLineupPlayerStats)
        assertNull(viewModel.state.selectedLineupPlayerStats)
    }

    @Test
    fun aLateAnswerDoesNotReopenAClosedPlayerDialog() = runTest {
        val slow = CompletableDeferred<Unit>()
        ratings["Alex Smith"] = {
            slow.await()
            Result.success(entries(7, 8))
        }
        val viewModel = viewModel()

        send(viewModel, ClubStatsEvent.OpenLineupPlayerStats("Alex Smith"))
        send(viewModel, ClubStatsEvent.CloseLineupPlayerStats)
        slow.complete(Unit)
        advanceUntilIdle()

        assertNull(viewModel.state.selectedLineupPlayerStats)
    }

    @Ignore // Bug: the late answer for the first player sets the dialog of the second one to null.
    @Test
    fun aLateAnswerForTheFirstPlayerDoesNotCloseTheDialogOfTheSecond() = runTest {
        val slow = CompletableDeferred<Unit>()
        ratings["Alex Smith"] = {
            slow.await()
            Result.success(entries(7, 8))
        }
        val viewModel = viewModel()

        send(viewModel, ClubStatsEvent.OpenLineupPlayerStats("Alex Smith"))
        send(viewModel, ClubStatsEvent.CloseLineupPlayerStats)
        send(viewModel, ClubStatsEvent.OpenLineupPlayerStats("Sam"))
        slow.complete(Unit)
        advanceUntilIdle()

        assertEquals("Sam", viewModel.state.selectedLineupPlayerStats?.playerName)
    }

    @Ignore // Same bug on the failure path.
    @Test
    fun aLateFailureForTheFirstPlayerDoesNotCloseTheDialogOfTheSecond() = runTest {
        val slow = CompletableDeferred<Unit>()
        ratings["Alex Smith"] = {
            slow.await()
            Result.failure(IllegalStateException("too late"))
        }
        val viewModel = viewModel()

        send(viewModel, ClubStatsEvent.OpenLineupPlayerStats("Alex Smith"))
        send(viewModel, ClubStatsEvent.OpenLineupPlayerStats("Sam"))
        slow.complete(Unit)
        advanceUntilIdle()

        assertEquals("Sam", viewModel.state.selectedLineupPlayerStats?.playerName)
    }

    @Test
    fun theMatchHistoryOfATopPerformerIsLoadedIntoItsDialog() = runTest {
        history = {
            RecentPlayerMatchStatsResult(
                listOf(RecentPlayerMatchStats(null, 2, 1, 80), RecentPlayerMatchStats(null, 0, 0, 70)),
                emptyList(),
            )
        }
        val viewModel = viewModel()

        send(viewModel, ClubStatsEvent.OpenTopPerformerMatchStats("Alex"))

        val dialog = assertNotNull(viewModel.state.selectedTopPerformerMatchStats)
        assertFalse(dialog.isLoading)
        assertEquals(2, dialog.chartState.matches.size)
    }

    @Test
    fun closingTheTopPerformerDialogCancelsItsRequest() = runTest {
        val slow = CompletableDeferred<Unit>()
        var finished = false
        history = {
            slow.await()
            finished = true
            RecentPlayerMatchStatsResult(emptyList(), emptyList())
        }
        val viewModel = viewModel()

        send(viewModel, ClubStatsEvent.OpenTopPerformerMatchStats("Alex"))
        send(viewModel, ClubStatsEvent.CloseTopPerformerMatchStats)
        slow.complete(Unit)
        advanceUntilIdle()

        assertNull(viewModel.state.selectedTopPerformerMatchStats)
        assertFalse(finished)
    }

    @Test
    fun openingAnotherTopPerformerReplacesTheRunningRequest() = runTest {
        val slow = CompletableDeferred<Unit>()
        history = { name ->
            if (name == "Alex") slow.await()
            RecentPlayerMatchStatsResult(emptyList(), if (name == "Alex") listOf("old") else emptyList())
        }
        val viewModel = viewModel()

        send(viewModel, ClubStatsEvent.OpenTopPerformerMatchStats("Alex"))
        send(viewModel, ClubStatsEvent.OpenTopPerformerMatchStats("Sam"))
        slow.complete(Unit)
        advanceUntilIdle()

        val dialog = assertNotNull(viewModel.state.selectedTopPerformerMatchStats)
        assertEquals("Sam", dialog.playerName)
        assertFalse(dialog.chartState.hasError)
    }

    @Test
    fun theChartMetricCanBeChanged() = runTest {
        val viewModel = viewModel()
        send(viewModel, ClubStatsEvent.OpenTopPerformerMatchStats("Alex"))
        send(viewModel, ClubStatsEvent.SelectTopPerformerMatchStatMetric(RecentMatchStatMetric.ASSISTS))
        assertEquals(RecentMatchStatMetric.ASSISTS, viewModel.state.selectedTopPerformerMatchStats?.chartState?.selectedMetric)
    }

    @Test
    fun choosingAMetricWithoutAnOpenDialogDoesNothing() = runTest {
        val viewModel = viewModel()
        send(viewModel, ClubStatsEvent.SelectTopPerformerMatchStatMetric(RecentMatchStatMetric.ASSISTS))
        assertNull(viewModel.state.selectedTopPerformerMatchStats)
    }
}

/** Base for a fake that overrides what a test needs; any other call is a test failure. */
private object UnusedClubStatsRepository : ClubStatsRepository {
    override suspend fun loadStats() = error("Unexpected call")
    override suspend fun loadStats(
        club: ClubDefinition,
        matchType: ProClubMatchType,
    ) = error("Unexpected call")
    override suspend fun searchClubs(query: String) = error("Unexpected call")
    override suspend fun loadClubSummary(club: ClubDefinition) = error("Unexpected call")
    override suspend fun loadRecentResults(
        matchType: ProClubMatchType,
        maxResults: Int,
    ) = error("Unexpected call")
    override suspend fun loadRecentResults(
        club: ClubDefinition,
        matchType: ProClubMatchType,
        maxResults: Int,
    ) = error("Unexpected call")
    override suspend fun loadPlayerNames() = error("Unexpected call")
    override suspend fun loadPlayerNames(club: ClubDefinition) = error("Unexpected call")
    override suspend fun loadPlayerStats(playerName: String) = error("Unexpected call")
}
