package com.example.ofcapp.feature.clubstats.presentation.details

import com.example.ofcapp.base.BaseEvent
import com.example.ofcapp.feature.clubstats.domain.model.ProClubMatchType
import com.example.ofcapp.feature.clubstats.presentation.ClubTopPerformerFilter
import com.example.ofcapp.feature.clubstats.presentation.components.RecentMatchStatMetric

sealed interface ClubDetailsEvent : BaseEvent {
    data object Refresh : ClubDetailsEvent
    data object ConsumeError : ClubDetailsEvent
    data class ChangeMatchType(val type: ProClubMatchType) : ClubDetailsEvent
    data class ChangeFilter(val filter: ClubTopPerformerFilter) : ClubDetailsEvent
    data class OpenTopPerformerMatchStats(val playerName: String) : ClubDetailsEvent
    data object CloseTopPerformerMatchStats : ClubDetailsEvent
    data class SelectTopPerformerMatchStatMetric(val metric: RecentMatchStatMetric) : ClubDetailsEvent
}
