package com.example.ofcapp.screens.survey

import com.example.ofcapp.base.BaseEvent

sealed interface SurveyScreenEvent : BaseEvent {
    data class OnRatingChanged(val playerName: String, val rating: Int) : SurveyScreenEvent

    data object SubmitRatings : SurveyScreenEvent

    data object EndPollAsHost : SurveyScreenEvent

    data object ConsumeSnackbarMessage : SurveyScreenEvent

    data object ConsumeNavigationTarget : SurveyScreenEvent
}
