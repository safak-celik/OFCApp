package com.example.ofcapp.firebase

import com.example.ofcapp.base.BaseEvent

sealed interface PollEvent : BaseEvent {
    data object StartPollAsHost : PollEvent
    data object EndPollAsHost : PollEvent
    data object ResetAllRatingsAsHost : PollEvent
    data class SubmitRatings(val ratings: Map<String, Int>) : PollEvent
    data object LoadSummary : PollEvent
    data class LoadPlayerRatings(val playerName: String) : PollEvent
    data object ConsumeActionState : PollEvent
}