package com.example.ofcapp.screens.summary.details

import com.example.ofcapp.base.BaseEvent

sealed interface PlayerRatingsDetailScreenEvent : BaseEvent {
    data object RefreshRatingsScreen : PlayerRatingsDetailScreenEvent
    data object ConsumeErrorMessage : PlayerRatingsDetailScreenEvent
    data class ToggleMonthGroup(val monthKey: String) : PlayerRatingsDetailScreenEvent
}

