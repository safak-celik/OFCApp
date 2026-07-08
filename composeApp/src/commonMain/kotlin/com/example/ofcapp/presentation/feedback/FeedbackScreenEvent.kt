package com.example.ofcapp.presentation.feedback

import com.example.ofcapp.base.BaseEvent

sealed interface FeedbackScreenEvent : BaseEvent {
    data class OnDesignRatingChanged(val rating: Int) : FeedbackScreenEvent

    data class OnFunctionalityRatingChanged(val rating: Int) : FeedbackScreenEvent

    data class OnOverallRatingChanged(val rating: Int) : FeedbackScreenEvent

    data class OnWishesChanged(val value: String) : FeedbackScreenEvent

    data object SubmitFeedback : FeedbackScreenEvent

    data object DismissPrompt : FeedbackScreenEvent

    data object ConsumeErrorMessage : FeedbackScreenEvent
}
