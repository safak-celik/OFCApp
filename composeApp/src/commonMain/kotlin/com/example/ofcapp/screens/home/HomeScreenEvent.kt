package com.example.ofcapp.screens.home

import com.example.ofcapp.base.BaseEvent

sealed interface HomeScreenEvent : BaseEvent {
    data class OnStartSurveyClick(val surveyIsAvailable: Boolean) : HomeScreenEvent
}