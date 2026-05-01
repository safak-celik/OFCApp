package com.example.ofcapp.screens.details

import com.example.ofcapp.base.BaseEvent

sealed interface PlayerRatingsDetailEvent : BaseEvent {
    data object RefreshRatings : PlayerRatingsDetailEvent
    data object ConsumeErrorMessage : PlayerRatingsDetailEvent
}

