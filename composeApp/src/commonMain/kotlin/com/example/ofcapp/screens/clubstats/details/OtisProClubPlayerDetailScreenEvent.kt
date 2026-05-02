package com.example.ofcapp.screens.clubstats.details

import com.example.ofcapp.base.BaseEvent

sealed interface OtisProClubPlayerDetailScreenEvent : BaseEvent {
    data object Refresh : OtisProClubPlayerDetailScreenEvent
    data object ConsumeErrorMessage : OtisProClubPlayerDetailScreenEvent
}

