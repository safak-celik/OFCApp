package com.example.ofcapp.presentation.summary

import com.example.ofcapp.base.BaseEvent

sealed interface SummaryScreenEvent : BaseEvent {
    data object RefreshSummaryScreen : SummaryScreenEvent

    data object ConsumeErrorMessage : SummaryScreenEvent
}
