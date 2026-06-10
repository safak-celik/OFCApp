package com.example.ofcapp.screens.clubstats

import com.example.ofcapp.base.BaseEvent

sealed interface ClubStatsEvent : BaseEvent {
    data object Refresh : ClubStatsEvent
    data object ConsumeErrorMessage : ClubStatsEvent
    data class ChangeMatchType(val matchType: ProClubMatchType) : ClubStatsEvent
    data class ChangeTopPerformerFilter(val filter: ClubTopPerformerFilter) : ClubStatsEvent
}
