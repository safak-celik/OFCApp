package com.example.clubsrating.presentation.feedback

import androidx.lifecycle.ViewModelStore
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import com.example.clubsrating.domain.model.feedback.AppFeedbackInput
import com.example.clubsrating.domain.repository.FeedbackRepository
import com.example.clubsrating.domain.usecase.feedback.SubmitAppFeedbackUseCase
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

@OptIn(ExperimentalCoroutinesApi::class)
class FeedbackScreenViewModelTest {
    private val store = ViewModelStore()
    private val settings = MapSettings()
    private val sent = mutableListOf<AppFeedbackInput>()
    private var result: Result<Unit> = Result.success(Unit)
    private var gate: CompletableDeferred<Unit>? = null

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        store.clear()
        Dispatchers.resetMain()
    }

    private fun viewModel(): FeedbackScreenViewModel {
        val repository = object : FeedbackRepository {
            override suspend fun submitFeedback(input: AppFeedbackInput): Result<Unit> {
                sent += input
                gate?.await()
                return result
            }
        }
        return FeedbackScreenViewModel(settings, SubmitAppFeedbackUseCase(repository)).also { store.put("feedback", it) }
    }

    private fun installedDaysAgo(days: Int) {
        settings.putLong("feedback_installed_at_ms", Clock.System.now().toEpochMilliseconds() - days.days.inWholeMilliseconds)
    }

    private fun filledIn(): FeedbackScreenViewModel = viewModel().apply {
        onEvent(FeedbackScreenEvent.OnDesignRatingChanged(4))
        onEvent(FeedbackScreenEvent.OnFunctionalityRatingChanged(5))
        onEvent(FeedbackScreenEvent.OnOverallRatingChanged(3))
    }

    private fun TestScope.submit(viewModel: FeedbackScreenViewModel) {
        viewModel.onEvent(FeedbackScreenEvent.SubmitFeedback)
        advanceUntilIdle()
    }

    @Test
    fun theFirstStartRemembersTheInstallationAndAsksNothing() {
        assertFalse(viewModel().state.shouldShowPrompt)
        assertNotNull(settings.getLongOrNull("feedback_installed_at_ms"))
    }

    @Test
    fun feedbackIsNotRequestedInTheFirstTwoWeeks() {
        installedDaysAgo(13)
        assertFalse(viewModel().state.shouldShowPrompt)
    }

    @Test
    fun feedbackIsRequestedAfterTwoWeeks() {
        installedDaysAgo(15)
        assertTrue(viewModel().state.shouldShowPrompt)
    }

    @Test
    fun theRequestCanBeDismissed() {
        installedDaysAgo(15)
        val viewModel = viewModel()
        viewModel.onEvent(FeedbackScreenEvent.DismissPrompt)
        assertFalse(viewModel.state.shouldShowPrompt)
    }

    @Test
    fun ratingsStayBetweenOneAndFive() {
        val viewModel = viewModel()
        viewModel.onEvent(FeedbackScreenEvent.OnDesignRatingChanged(9))
        viewModel.onEvent(FeedbackScreenEvent.OnFunctionalityRatingChanged(0))
        viewModel.onEvent(FeedbackScreenEvent.OnOverallRatingChanged(-3))
        assertEquals(5, viewModel.state.designRating)
        assertEquals(1, viewModel.state.functionalityRating)
        assertEquals(1, viewModel.state.overallRating)
    }

    @Test
    fun theTextIsLimited() {
        val viewModel = viewModel()
        viewModel.onEvent(FeedbackScreenEvent.OnWishesChanged("a".repeat(6000)))
        assertEquals(FeedbackScreenViewState.MAX_WISHES_LENGTH, viewModel.state.wishesLength)
    }

    @Test
    fun nothingIsSentBeforeAllThreeRatingsAreGiven() = runTest {
        val viewModel = viewModel()
        viewModel.onEvent(FeedbackScreenEvent.OnDesignRatingChanged(4))
        submit(viewModel)
        assertTrue(sent.isEmpty())
    }

    @Test
    fun theFeedbackIsSentWithTrimmedText() = runTest {
        val viewModel = filledIn()
        viewModel.onEvent(FeedbackScreenEvent.OnWishesChanged("  more stats  "))
        submit(viewModel)
        assertEquals("more stats", sent.single().wishes)
        assertEquals(3, sent.single().overallRating)
    }

    @Test
    fun aSecondTapWhileSendingDoesNotSendTwice() = runTest {
        gate = CompletableDeferred()
        val viewModel = filledIn()
        submit(viewModel)
        submit(viewModel)
        assertEquals(1, sent.size)
        gate?.complete(Unit)
    }

    @Test
    fun sentFeedbackIsNotRequestedAgain() = runTest {
        installedDaysAgo(15)
        val viewModel = filledIn()
        submit(viewModel)
        assertTrue(viewModel.state.submissionSucceeded)
        assertFalse(viewModel().state.shouldShowPrompt)
    }

    @Test
    fun aFailureIsReportedWithItsReasonAndKeepsTheInput() = runTest {
        result = Result.failure(AppFailureException(AppError.NO_INTERNET, "offline"))
        val viewModel = filledIn()
        submit(viewModel)
        assertEquals(AppError.NO_INTERNET, viewModel.state.failure?.error)
        assertFalse(viewModel.state.isSubmitting)
        assertFalse(viewModel.state.hasSubmitted)
        assertEquals(4, viewModel.state.designRating)
    }

    @Test
    fun dismissingTheErrorRemovesIt() = runTest {
        result = Result.failure(IllegalStateException("broken"))
        val viewModel = filledIn()
        submit(viewModel)
        viewModel.onEvent(FeedbackScreenEvent.ConsumeErrorMessage)
        assertNull(viewModel.state.failure)
    }
}
