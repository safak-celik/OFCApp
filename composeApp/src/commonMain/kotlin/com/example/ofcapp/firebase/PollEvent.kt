package com.example.ofcapp.firebase

import com.example.ofcapp.base.BaseEvent

sealed interface PollEvent : BaseEvent {
    data object StartPollAsHost : PollEvent
    data class SubmitRatings(val ratings: Map<String, Int>) : PollEvent
    data object ConsumeActionState : PollEvent
}