package com.example.clubsrating.presentation.survey

import com.example.clubsrating.base.BaseEvent

sealed interface SurveyScreenEvent : BaseEvent {
    data class OnRatingChanged(val playerName: String, val rating: Int) : SurveyScreenEvent

    data class ClearRating(val playerName: String) : SurveyScreenEvent

    data object SubmitRatings : SurveyScreenEvent

    data object EndPollAsHost : SurveyScreenEvent

    data object ConsumeNavigationTarget : SurveyScreenEvent

    data object DismissSubmitError : SurveyScreenEvent

    data object DismissEndError : SurveyScreenEvent
}
