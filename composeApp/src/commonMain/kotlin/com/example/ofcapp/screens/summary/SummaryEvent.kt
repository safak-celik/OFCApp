package com.example.ofcapp.screens.summary

import com.example.ofcapp.base.BaseEvent

sealed interface SummaryEvent : BaseEvent {
    data object RefreshSummary : SummaryEvent
    data object ConsumeErrorMessage : SummaryEvent
}

