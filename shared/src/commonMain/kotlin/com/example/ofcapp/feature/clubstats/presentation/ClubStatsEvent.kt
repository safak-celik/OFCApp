package com.example.ofcapp.feature.clubstats.presentation

import com.example.ofcapp.base.BaseEvent
import com.example.ofcapp.feature.clubstats.domain.model.ProClubMatchType
import com.example.ofcapp.feature.clubstats.presentation.components.RecentMatchStatMetric

sealed interface ClubStatsEvent : BaseEvent {
    data object Refresh : ClubStatsEvent
    data object ConsumeErrorMessage : ClubStatsEvent
    data class ChangeMatchType(val matchType: ProClubMatchType) : ClubStatsEvent
    data class ChangeTopPerformerFilter(val filter: ClubTopPerformerFilter) : ClubStatsEvent
    data class OpenLineupPlayerStats(val playerName: String) : ClubStatsEvent
    data object CloseLineupPlayerStats : ClubStatsEvent
    data class OpenTopPerformerMatchStats(val playerName: String) : ClubStatsEvent
    data object CloseTopPerformerMatchStats : ClubStatsEvent
    data class SelectTopPerformerMatchStatMetric(val metric: RecentMatchStatMetric) : ClubStatsEvent
}
