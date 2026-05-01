package com.example.ofcapp.screens.summary

import com.example.ofcapp.base.BaseEvent

sealed interface SummaryScreenEvent : BaseEvent {
    data object RefreshSummaryScreen : SummaryScreenEvent
    data object ConsumeErrorMessage : SummaryScreenEvent
}

