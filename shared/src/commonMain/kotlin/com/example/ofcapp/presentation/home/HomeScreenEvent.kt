package com.example.ofcapp.presentation.home

import com.example.ofcapp.base.BaseEvent
import com.example.ofcapp.feature.clubstats.presentation.components.RecentMatchStatMetric

sealed interface HomeScreenEvent : BaseEvent {
    data object Refresh : HomeScreenEvent

    data object ConsumeErrorMessage : HomeScreenEvent

    data class SelectMatchStatMetric(val metric: RecentMatchStatMetric) : HomeScreenEvent
}
