package com.example.clubsrating.presentation.feedback

import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.components.error.ActionFailure

data class FeedbackScreenViewState(
    val shouldShowPrompt: Boolean,
    val designRating: Int,
    val functionalityRating: Int,
    val overallRating: Int,
    val wishes: String,
    val isSubmitting: Boolean,
    val hasSubmitted: Boolean,
    val failure: ActionFailure? = null,
    val submissionSucceeded: Boolean = false,
) : BaseViewState {
    val wishesLength: Int get() = wishes.length

    val canSubmit: Boolean
        get() =
            !isSubmitting &&
                designRating in 1..5 &&
                functionalityRating in 1..5 &&
                overallRating in 1..5 &&
                wishes.length <= MAX_WISHES_LENGTH

    companion object {
        const val MAX_WISHES_LENGTH = 5000

        fun initial(): FeedbackScreenViewState = FeedbackScreenViewState(
            shouldShowPrompt = false,
            designRating = 0,
            functionalityRating = 0,
            overallRating = 0,
            wishes = "",
            isSubmitting = false,
            hasSubmitted = false,
        )
    }
}
