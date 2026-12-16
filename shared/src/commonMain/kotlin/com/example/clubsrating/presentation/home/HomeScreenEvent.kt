package com.example.clubsrating.presentation.home

import com.example.clubsrating.base.BaseEvent
import com.example.clubsrating.feature.clubstats.presentation.components.RecentMatchStatMetric

sealed interface HomeScreenEvent : BaseEvent {
    data object Refresh : HomeScreenEvent

    data object ConsumeErrorMessage : HomeScreenEvent

    data class SelectMatchStatMetric(val metric: RecentMatchStatMetric) : HomeScreenEvent
}
