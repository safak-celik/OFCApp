package com.example.ofcapp.screens.clubstats

import com.example.ofcapp.base.BaseEvent

sealed interface OtisProClubStatsEvent : BaseEvent {
    data object Refresh : OtisProClubStatsEvent
    data object ConsumeErrorMessage : OtisProClubStatsEvent
}

