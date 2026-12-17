package com.example.clubsrating.presentation.summary

import androidx.lifecycle.ViewModelStore
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import com.example.clubsrating.feature.poll.UnusedPollRepository
import com.example.clubsrating.feature.poll.UnusedPotdRepository
import com.example.clubsrating.feature.poll.domain.model.PlayerSummary
import com.example.clubsrating.feature.poll.domain.model.PotdWinner
import com.example.clubsrating.feature.poll.domain.repository.PollRepository
import com.example.clubsrating.feature.poll.domain.repository.PotdRepository
import com.example.clubsrating.feature.poll.domain.usecase.poll.LoadCurrentPollSummaryUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.LoadCurrentPotdWinnerUseCase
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SummaryViewModelTest {
    private val store = ViewModelStore()
    private val alex = PlayerSummary(playerName = "Alex", ratingCount = 4, averageRating = 7.5)
    private val winner = PotdWinner(playerName = "Sam", potdId = "round", voteCount = 3, awardedAtMs = 1)
    private var summary: Result<List<PlayerSummary>> = Result.success(listOf(alex))
    private var potd: Result<PotdWinner?> = Result.success(winner)
    private var summaryGate: CompletableDeferred<Unit>? = null
    private var potdRequests = 0

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        store.clear()
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel(): SummaryViewModel {
        // Only the two loading calls are of interest; any other call fails the test.
        val polls = object : PollRepository by UnusedPollRepository {
            override suspend fun loadCurrentPollSummary(): Result<List<PlayerSummary>> {
                summaryGate?.await()
                return summary
            }
        }
        val potds = object : PotdRepository by UnusedPotdRepository {
            override suspend fun loadCurrentWinner(): Result<PotdWinner?> {
                potdRequests++
                return potd
            }
        }
        return SummaryViewModel(LoadCurrentPollSummaryUseCase(polls), LoadCurrentPotdWinnerUseCase(potds))
            .also {
                store.put("summary", it)
                runCurrent()
            }
    }

    @Test
    fun ratingsAndWinnerAreLoadedOnStart() = runTest {
        val viewModel = viewModel()
        assertEquals(listOf(alex), viewModel.state.summaryEntries)
        assertEquals(winner, viewModel.state.currentPotdWinner)
        assertFalse(viewModel.state.isLoading)
        assertNull(viewModel.state.screenError)
    }

    @Test
    fun theWinnerIsRequestedWithoutWaitingForTheRatings() = runTest {
        summaryGate = CompletableDeferred()
        val viewModel = viewModel()

        assertTrue(viewModel.state.isLoading)
        assertEquals(1, potdRequests)

        summaryGate?.complete(Unit)
        advanceUntilIdle()
        assertFalse(viewModel.state.isLoading)
    }

    @Test
    fun aRoundWithoutWinnerIsNotAnError() = runTest {
        potd = Result.success(null)
        val viewModel = viewModel()
        assertNull(viewModel.state.currentPotdWinner)
        assertNull(viewModel.state.error)
    }

    @Test
    fun aFailedWinnerLookupStillShowsTheRatings() = runTest {
        potd = Result.failure(IllegalStateException("potd down"))
        val viewModel = viewModel()
        assertEquals(listOf(alex), viewModel.state.summaryEntries)
        assertNull(viewModel.state.error)
    }

    @Test
    fun failedRatingsAreReportedWithTheirReason() = runTest {
        summary = Result.failure(AppFailureException(AppError.NO_INTERNET, "offline"))
        val viewModel = viewModel()
        assertEquals(AppError.NO_INTERNET, viewModel.state.error)
        assertFalse(viewModel.state.screenError?.hasData ?: true)
    }

    @Test
    fun theWinnerIsShownEvenIfTheRatingsFailed() = runTest {
        summary = Result.failure(IllegalStateException("broken"))
        assertEquals(winner, viewModel().state.currentPotdWinner)
    }

    @Test
    fun aFailedRefreshKeepsTheRatingsThatAreAlreadyThere() = runTest {
        val viewModel = viewModel()
        summary = Result.failure(AppFailureException(AppError.TIMEOUT, "slow"))

        viewModel.onEvent(SummaryScreenEvent.RefreshSummaryScreen)
        advanceUntilIdle()

        assertEquals(listOf(alex), viewModel.state.summaryEntries)
        assertEquals(AppError.TIMEOUT, viewModel.state.error)
        assertTrue(viewModel.state.screenError?.hasData ?: false)
    }

    @Test
    fun aSuccessfulRetryClearsTheError() = runTest {
        summary = Result.failure(IllegalStateException("broken"))
        val viewModel = viewModel()
        summary = Result.success(listOf(alex))

        viewModel.onEvent(SummaryScreenEvent.RefreshSummaryScreen)
        advanceUntilIdle()

        assertNull(viewModel.state.error)
        assertEquals(listOf(alex), viewModel.state.summaryEntries)
    }
}
