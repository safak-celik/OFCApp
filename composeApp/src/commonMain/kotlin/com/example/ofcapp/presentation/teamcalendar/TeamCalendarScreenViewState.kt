package com.example.ofcapp.presentation.teamcalendar

import com.example.ofcapp.base.BaseViewState
import kotlinx.datetime.LocalDate

data class CreateEventDraft(val type: CalendarEventType, val hour: Int, val minute: Int)

data class TeamCalendarScreenViewState(
    val currentUserId: String? = null,
    val selectedDate: LocalDate? = null,
    val allEvents: List<CalendarEventUiModel> = emptyList(),
    val selectedDayEvents: List<CalendarEventUiModel> = emptyList(),
    val isCurrentUserHost: Boolean = false,
    val isHostStatusResolved: Boolean = false,
    val customEvents: List<CalendarEventUiModel> = emptyList(),
    val isCreateDialogOpen: Boolean = false,
    val createDraft: CreateEventDraft = CreateEventDraft(type = CalendarEventType.TRAINING, hour = 20, minute = 0),
    val participantsDialogTitle: String? = null,
    val participantsDialogAgreeNames: List<String> = emptyList(),
    val participantsDialogDisagreeNames: List<String> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
) : BaseViewState
