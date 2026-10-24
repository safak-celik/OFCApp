package com.example.ofcapp.presentation.clubstats.details

import com.example.ofcapp.base.BaseEvent
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import com.example.ofcapp.presentation.clubstats.ClubTopPerformerFilter

sealed interface ClubDetailsEvent : BaseEvent {
    data object Refresh : ClubDetailsEvent
    data object ConsumeError : ClubDetailsEvent
    data class ChangeMatchType(val type: ProClubMatchType) : ClubDetailsEvent
    data class ChangeFilter(val filter: ClubTopPerformerFilter) : ClubDetailsEvent
}
