package com.example.clubsrating.presentation.summary

import androidx.lifecycle.ViewModelStore
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import com.example.clubsrating.feature.poll.UnusedPollRepository
import com.example.clubsrating.feature.poll.UnusedPotdRepository
import com.example.clubsrating.feature.poll.domain.model.PlayerSummary
import com.example.clubsrating.feature.poll.domain.model.PollResults
import com.example.clubsrating.feature.poll.domain.model.PollSession
import com.example.clubsrating.feature.poll.domain.model.PotdWinner
import com.example.clubsrating.feature.poll.domain.repository.PollRepository
import com.example.clubsrating.feature.poll.domain.repository.PotdRepository
import com.example.clubsrating.feature.poll.domain.usecase.poll.HasUserVotedUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.ObservePollResultsUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.ObservePollStateUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.ObserveCurrentPotdWinnerUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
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
    private val sam = PlayerSummary(playerName = "Sam", ratingCount = 3, averageRating = 8.1)
    private val winner = PotdWinner(playerName = "Sam", potdId = "round", voteCount = 3, awardedAtMs = 1)

    // Stand-ins for the two Firestore listeners: a test decides what they deliver, and when.
    private val summaries = MutableSharedFlow<Result<PollResults>>(replay = 1)
    private val rounds = MutableSharedFlow<Result<PollSession>>(replay = 1)
    private var hasVoted = true
    private val winners = MutableSharedFlow<Result<PotdWinner?>>(replay = 1)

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
        // Only the two listeners are of interest; any other call fails the test.
        val polls = object : PollRepository by UnusedPollRepository {
            override fun observePollResults(): Flow<Result<PollResults>> = summaries

            override fun observePollState(): Flow<Result<PollSession>> = rounds

            override suspend fun hasUserVoted(): Result<Boolean> = Result.success(hasVoted)
        }
        val potds = object : PotdRepository by UnusedPotdRepository {
            override fun observeCurrentWinner(): Flow<Result<PotdWinner?>> = winners
        }
        return SummaryViewModel(
            ObservePollResultsUseCase(polls),
            ObservePollStateUseCase(polls),
            HasUserVotedUseCase(polls),
            ObserveCurrentPotdWinnerUseCase(potds),
        )
            .also {
                store.put("summary", it)
                runCurrent()
            }
    }

    private fun TestScope.deliver(
        result: Result<List<PlayerSummary>>,
        roundIds: Set<String> = emptySet(),
    ) {
        summaries.tryEmit(result.map { PollResults(it, roundIds) })
        runCurrent()
    }

    private fun TestScope.round(
        isActive: Boolean,
        id: String = "round2",
    ) {
        rounds.tryEmit(Result.success(PollSession(isActive = isActive, endTimeMs = 0L, pollId = id, selectedParticipants = emptyList())))
        runCurrent()
    }

    @Test
    fun aVoterSeesThatTheOthersAreStillVoting() = runTest {
        val viewModel = viewModel()
        deliver(Result.success(listOf(alex)))
        round(isActive = true)

        assertEquals(SummaryRoundStatus.WAITING_FOR_OTHERS, viewModel.state.roundStatus)
    }

    @Test
    fun someoneWhoHasNotVotedSeesNoStatus() = runTest {
        hasVoted = false
        val viewModel = viewModel()
        round(isActive = true)

        assertNull(viewModel.state.roundStatus)
    }

    @Test
    fun theEndOfTheRoundShowsThatTheResultIsBeingCalculated() = runTest {
        val viewModel = viewModel()
        deliver(Result.success(listOf(alex)))
        round(isActive = true)
        round(isActive = false)

        assertEquals(SummaryRoundStatus.CALCULATING, viewModel.state.roundStatus)
    }

    @Test
    fun theStatusDisappearsTogetherWithTheArrivalOfTheResult() = runTest {
        val viewModel = viewModel()
        deliver(Result.success(listOf(alex)))
        round(isActive = true)
        round(isActive = false)

        deliver(Result.success(listOf(sam, alex)), roundIds = setOf("round2"))

        assertNull(viewModel.state.roundStatus)
        assertEquals(listOf(sam, alex), viewModel.state.summaryEntries)
        assertTrue(viewModel.state.hasResultArrived)

        viewModel.onEvent(SummaryScreenEvent.ConsumeResultArrived)
        assertFalse(viewModel.state.hasResultArrived)
    }

    @Test
    fun theResultOfAnotherRoundDoesNotEndTheWait() = runTest {
        val viewModel = viewModel()
        round(isActive = true)
        round(isActive = false)

        deliver(Result.success(listOf(alex)), roundIds = setOf("round1"))

        assertEquals(SummaryRoundStatus.CALCULATING, viewModel.state.roundStatus)
        assertFalse(viewModel.state.hasResultArrived)
    }

    @Test
    fun aRoundThatWasAlreadyOverWhenTheScreenOpenedShowsNoStatus() = runTest {
        val viewModel = viewModel()
        round(isActive = false)

        assertNull(viewModel.state.roundStatus)
    }

    @Test
    fun calculatingStopsWhenNoResultComes() = runTest {
        val viewModel = viewModel()
        round(isActive = true)
        round(isActive = false)

        advanceTimeBy(30_001)
        runCurrent()

        assertNull(viewModel.state.roundStatus)
    }

    @Test
    fun aNewRoundReplacesTheWaitForThePreviousOne() = runTest {
        val viewModel = viewModel()
        round(isActive = true)
        round(isActive = false)
        hasVoted = false

        round(isActive = true, id = "round3")

        assertNull(viewModel.state.roundStatus)
    }

    private fun TestScope.deliverWinner(result: Result<PotdWinner?>) {
        winners.tryEmit(result)
        runCurrent()
    }

    @Test
    fun itIsLoadingUntilTheFirstResultsArrive() = runTest {
        val viewModel = viewModel()
        assertTrue(viewModel.state.isLoading)

        deliver(Result.success(listOf(alex)))

        assertFalse(viewModel.state.isLoading)
        assertEquals(listOf(alex), viewModel.state.summaryEntries)
    }

    @Test
    fun resultsPublishedWhileTheScreenIsOpenAppearWithoutARefresh() = runTest {
        val viewModel = viewModel()
        deliver(Result.success(listOf(alex)))

        deliver(Result.success(listOf(sam, alex)))

        assertEquals(listOf(sam, alex), viewModel.state.summaryEntries)
    }

    @Test
    fun aWinnerCountedWhileTheScreenIsOpenAppearsWithoutARefresh() = runTest {
        val viewModel = viewModel()
        deliverWinner(Result.success(null))
        assertNull(viewModel.state.currentPotdWinner)

        deliverWinner(Result.success(winner))

        assertEquals(winner, viewModel.state.currentPotdWinner)
    }

    @Test
    fun theWinnerDoesNotWaitForTheRatings() = runTest {
        val viewModel = viewModel()
        deliverWinner(Result.success(winner))

        assertEquals(winner, viewModel.state.currentPotdWinner)
        assertTrue(viewModel.state.isLoading)
    }

    @Test
    fun aFailedWinnerListenerStillShowsTheRatings() = runTest {
        val viewModel = viewModel()
        deliverWinner(Result.failure(IllegalStateException("potd down")))
        deliver(Result.success(listOf(alex)))

        assertEquals(listOf(alex), viewModel.state.summaryEntries)
        assertNull(viewModel.state.error)
    }

    @Test
    fun failedRatingsAreReportedWithTheirReason() = runTest {
        val viewModel = viewModel()
        deliver(Result.failure(AppFailureException(AppError.NO_INTERNET, "offline")))

        assertEquals(AppError.NO_INTERNET, viewModel.state.error)
        assertFalse(viewModel.state.screenError?.hasData ?: true)
    }

    @Test
    fun aLaterFailureKeepsTheRatingsThatAreAlreadyThere() = runTest {
        val viewModel = viewModel()
        deliver(Result.success(listOf(alex)))

        deliver(Result.failure(AppFailureException(AppError.TIMEOUT, "slow")))

        assertEquals(listOf(alex), viewModel.state.summaryEntries)
        assertTrue(viewModel.state.screenError?.hasData ?: false)
    }

    @Test
    fun noAnswerAtAllEndsTheLoadingStateWithAnError() = runTest {
        val viewModel = viewModel()

        advanceTimeBy(10_001)
        runCurrent()

        assertFalse(viewModel.state.isLoading)
        assertEquals(AppError.TIMEOUT, viewModel.state.error)
    }

    @Test
    fun resultsThatArriveAfterTheTimeoutReplaceTheError() = runTest {
        val viewModel = viewModel()
        advanceTimeBy(10_001)
        runCurrent()

        deliver(Result.success(listOf(alex)))

        assertNull(viewModel.state.error)
        assertEquals(listOf(alex), viewModel.state.summaryEntries)
    }

    @Test
    fun resultsInTimeCancelTheTimeout() = runTest {
        val viewModel = viewModel()
        deliver(Result.success(listOf(alex)))

        advanceTimeBy(60_000)
        runCurrent()

        assertNull(viewModel.state.error)
    }

    @Test
    fun aRefreshListensAgainOnce() = runTest {
        val viewModel = viewModel()
        deliver(Result.success(listOf(alex)))

        viewModel.onEvent(SummaryScreenEvent.RefreshSummaryScreen)
        runCurrent()

        assertEquals(1, summaries.subscriptionCount.value)
        assertEquals(1, winners.subscriptionCount.value)
        assertFalse(viewModel.state.isLoading)
    }
}
