package com.example.ofcapp.screens.clubstats.details

import com.example.ofcapp.base.BaseEvent

sealed interface PlayerDetailScreenEvent : BaseEvent {
    data object Refresh : PlayerDetailScreenEvent
    data object ConsumeErrorMessage : PlayerDetailScreenEvent
}

