package com.example.clubsrating.presentation.feedback

import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.FeatureAnalyticsEvent
import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.core.error.toAppError
import com.example.clubsrating.domain.model.feedback.AppFeedbackInput
import com.example.clubsrating.domain.usecase.feedback.SubmitAppFeedbackUseCase
import com.russhwolf.settings.Settings
import kotlin.time.Clock

class FeedbackScreenViewModel(
    private val settings: Settings,
    private val submitAppFeedbackUseCase: SubmitAppFeedbackUseCase,
    initialState: FeedbackScreenViewState = FeedbackScreenViewState.initial(),
) : BaseViewModel<FeedbackScreenViewState, FeedbackScreenEvent>(initialState = initialState) {

    init {
        resolveFeedbackPromptVisibility()
    }

    override fun onEvent(event: FeedbackScreenEvent) {
        when (event) {
            is FeedbackScreenEvent.OnDesignRatingChanged -> updateState { copy(designRating = event.rating.coerceIn(1, 5)) }
            is FeedbackScreenEvent.OnFunctionalityRatingChanged -> updateState { copy(functionalityRating = event.rating.coerceIn(1, 5)) }
            is FeedbackScreenEvent.OnOverallRatingChanged -> updateState { copy(overallRating = event.rating.coerceIn(1, 5)) }
            is FeedbackScreenEvent.OnWishesChanged -> updateState {
                copy(
                    wishes = event.value.take(FeedbackScreenViewState.MAX_WISHES_LENGTH),
                )
            }

            FeedbackScreenEvent.SubmitFeedback -> {
                AnalyticsManager.logEvent(FeatureAnalyticsEvent.FEEDBACK_SUBMIT_CLICKED)
                submitFeedback()
            }
            FeedbackScreenEvent.DismissPrompt -> updateState { copy(shouldShowPrompt = false) }
            FeedbackScreenEvent.ConsumeErrorMessage -> updateState { copy(failure = null) }
        }
    }

    private fun resolveFeedbackPromptVisibility() {
        val nowMs = Clock.System.now().toEpochMilliseconds()
        val installedAtMs = settings.getLongOrNull(KEY_INSTALLED_AT_MS)

        if (installedAtMs == null) {
            settings.putLong(KEY_INSTALLED_AT_MS, nowMs)
            updateState { copy(shouldShowPrompt = false) }
            return
        }

        val isAlreadySubmitted = settings.getBoolean(KEY_FEEDBACK_SUBMITTED, defaultValue = false)
        val shouldShow = !isAlreadySubmitted && (nowMs - installedAtMs) >= FEEDBACK_DELAY_MS

        updateState {
            copy(
                shouldShowPrompt = shouldShow,
                hasSubmitted = isAlreadySubmitted,
            )
        }
    }

    private var failureCount = 0

    private fun submitFeedback() {
        if (!state.canSubmit) {
            return
        }

        updateState {
            copy(
                isSubmitting = true,
                failure = null,
            )
        }

        val installedAtMs = settings.getLongOrNull(KEY_INSTALLED_AT_MS) ?: 0L

        launchAction {
            val result =
                submitAppFeedbackUseCase(
                    AppFeedbackInput(
                        designRating = state.designRating,
                        functionalityRating = state.functionalityRating,
                        overallRating = state.overallRating,
                        wishes = state.wishes.trim(),
                        installedAtMs = installedAtMs,
                    ),
                )

            result
                .onSuccess {
                    AnalyticsManager.logEvent(FeatureAnalyticsEvent.FEEDBACK_SUCCEEDED)
                    settings.putBoolean(KEY_FEEDBACK_SUBMITTED, true)
                    updateState {
                        copy(
                            isSubmitting = false,
                            hasSubmitted = true,
                            shouldShowPrompt = false,
                            submissionSucceeded = true,
                        )
                    }
                }
                .onFailure { throwable ->
                    AnalyticsManager.logEvent(FeatureAnalyticsEvent.FEEDBACK_FAILED)
                    updateState {
                        copy(
                            isSubmitting = false,
                            failure = ActionFailure(throwable.toAppError(), ++failureCount),
                        )
                    }
                }
        }
    }

    private companion object {
        const val KEY_INSTALLED_AT_MS = "feedback_installed_at_ms"
        const val KEY_FEEDBACK_SUBMITTED = "feedback_submitted"

        /**
         *  For Now 14 days after Installation
         **/
        const val FEEDBACK_DELAY_MS = 14L * 24L * 60L * 60L * 1000L
    }
}
