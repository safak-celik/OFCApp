package com.example.ofcapp.screens.home

import com.example.ofcapp.base.BaseEvent

sealed interface HomeScreenEvent : BaseEvent {
    data object Refresh : HomeScreenEvent

    data object ConsumeErrorMessage : HomeScreenEvent
}
