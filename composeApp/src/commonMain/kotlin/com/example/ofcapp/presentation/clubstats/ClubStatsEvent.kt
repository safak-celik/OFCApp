package com.example.ofcapp.presentation.clubstats

import com.example.ofcapp.base.BaseEvent
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType

sealed interface ClubStatsEvent : BaseEvent {
    data object Refresh : ClubStatsEvent
    data object ConsumeErrorMessage : ClubStatsEvent
    data class ChangeMatchType(val matchType: ProClubMatchType) : ClubStatsEvent
    data class ChangeTopPerformerFilter(val filter: ClubTopPerformerFilter) : ClubStatsEvent
    data class OpenLineupPlayerStats(val playerName: String) : ClubStatsEvent
    data object CloseLineupPlayerStats : ClubStatsEvent
}
