package com.example.clubsrating.presentation.summary

import com.example.clubsrating.base.BaseEvent

sealed interface SummaryScreenEvent : BaseEvent {
    data object RefreshSummaryScreen : SummaryScreenEvent

    data object ConsumeResultArrived : SummaryScreenEvent
}
