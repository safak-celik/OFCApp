package com.example.clubsrating.presentation.feedback

import androidx.lifecycle.ViewModelStore
import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.AnalyticsRecorder
import com.example.clubsrating.analytics.FeatureAnalyticsEvent
import com.example.clubsrating.domain.model.feedback.AppFeedbackInput
import com.example.clubsrating.domain.repository.FeedbackRepository
import com.example.clubsrating.domain.usecase.feedback.SubmitAppFeedbackUseCase
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class FeedbackAnalyticsTest {
    @Test
    fun submitClicksRespectConsentAndAreNotReplayed() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val recorder = AnalyticsRecorder(enabled = false)
        val store = ViewModelStore()
        try {
            val useCase = SubmitAppFeedbackUseCase(object : FeedbackRepository {
                override suspend fun submitFeedback(input: AppFeedbackInput): Result<Unit> = Result.success(Unit)
            })
            val viewModel = FeedbackScreenViewModel(MapSettings(), useCase).also { store.put("feedback", it) }
            viewModel.onEvent(FeedbackScreenEvent.SubmitFeedback)
            assertTrue(recorder.events.isEmpty())
            AnalyticsManager.setTrackingEnabled(true)
            assertTrue(recorder.events.isEmpty())
            viewModel.onEvent(FeedbackScreenEvent.SubmitFeedback)
            assertEquals(
                listOf<Pair<String, Map<String, Any>?>>(FeatureAnalyticsEvent.FEEDBACK_SUBMIT_CLICKED.value to null),
                recorder.events,
            )
        } finally {
            store.clear()
            recorder.restore()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun successIsOnlyLoggedForConfirmedSubmissionAndNeverForPersistedState() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val recorder = AnalyticsRecorder()
        val store = ViewModelStore()
        try {
            var result: Result<Unit> = Result.failure(IllegalStateException("private error"))
            val useCase = SubmitAppFeedbackUseCase(object : FeedbackRepository {
                override suspend fun submitFeedback(input: AppFeedbackInput): Result<Unit> = result
            })
            val settings = MapSettings()
            val viewModel = FeedbackScreenViewModel(
                settings,
                useCase,
                FeedbackScreenViewState.initial().copy(
                    designRating = 5,
                    functionalityRating = 4,
                    overallRating = 5,
                    wishes = "private feedback",
                ),
            ).also { store.put("feedback", it) }
            viewModel.onEvent(FeedbackScreenEvent.SubmitFeedback)
            advanceUntilIdle()
            assertFalse(viewModel.state.submissionSucceeded)
            assertEquals(
                listOf(FeatureAnalyticsEvent.FEEDBACK_SUBMIT_CLICKED.value, FeatureAnalyticsEvent.FEEDBACK_FAILED.value),
                recorder.events.map { it.first },
            )
            result = Result.success(Unit)
            viewModel.onEvent(FeedbackScreenEvent.SubmitFeedback)
            advanceUntilIdle()
            assertTrue(viewModel.state.submissionSucceeded)
            assertEquals(
                listOf(
                    FeatureAnalyticsEvent.FEEDBACK_SUBMIT_CLICKED.value,
                    FeatureAnalyticsEvent.FEEDBACK_FAILED.value,
                    FeatureAnalyticsEvent.FEEDBACK_SUBMIT_CLICKED.value,
                    FeatureAnalyticsEvent.FEEDBACK_SUCCEEDED.value,
                ),
                recorder.events.map { it.first },
            )
            assertNull(recorder.events.last().second)
            viewModel.onEvent(FeedbackScreenEvent.ConsumeErrorMessage)
            val restored = FeedbackScreenViewModel(settings, useCase).also { store.put("restored", it) }
            assertTrue(restored.state.hasSubmitted)
            assertFalse(restored.state.submissionSucceeded)
            advanceUntilIdle()
            assertEquals(4, recorder.events.size)
        } finally {
            store.clear()
            recorder.restore()
            Dispatchers.resetMain()
        }
    }
}
