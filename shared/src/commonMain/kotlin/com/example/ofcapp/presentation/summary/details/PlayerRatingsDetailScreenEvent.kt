package com.example.ofcapp.presentation.summary.details

import com.example.ofcapp.base.BaseEvent
import com.example.ofcapp.feature.clubstats.presentation.components.RecentMatchStatMetric

sealed interface PlayerRatingsDetailScreenEvent : BaseEvent {
    data object RefreshRatingsScreen : PlayerRatingsDetailScreenEvent

    data object ConsumeErrorMessage : PlayerRatingsDetailScreenEvent

    data class ToggleMonthGroup(val monthKey: String) : PlayerRatingsDetailScreenEvent

    data object OnOpenInvalidRatingBottomSheet : PlayerRatingsDetailScreenEvent

    data object OnCloseInvalidRatingBottomSheet : PlayerRatingsDetailScreenEvent

    data class SelectMatchStatMetric(val metric: RecentMatchStatMetric) : PlayerRatingsDetailScreenEvent
}
