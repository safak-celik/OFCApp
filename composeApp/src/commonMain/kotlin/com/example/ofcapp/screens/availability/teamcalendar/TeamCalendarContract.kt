package com.example.ofcapp.screens.availability.teamcalendar

import com.example.ofcapp.base.BaseEvent
import com.example.ofcapp.base.BaseViewState
import kotlinx.datetime.LocalDate

sealed interface TeamCalendarEvent : BaseEvent {
    data object Initialize : TeamCalendarEvent

    data object Refresh : TeamCalendarEvent

    data class SelectDate(val date: LocalDate) : TeamCalendarEvent

    data object OpenCreateEventDialog : TeamCalendarEvent

    data object DismissCreateEventDialog : TeamCalendarEvent

    data class SetDraftType(val type: CalendarEventType) : TeamCalendarEvent

    data class SetDraftHour(val hour: Int) : TeamCalendarEvent

    data class SetDraftMinute(val minute: Int) : TeamCalendarEvent

    data object CreateEventForSelectedDate : TeamCalendarEvent

    data class ToggleLike(val eventId: String) : TeamCalendarEvent

    data class ToggleDislike(val eventId: String) : TeamCalendarEvent

    data class DeleteEvent(val eventId: String) : TeamCalendarEvent

    data class ShowParticipants(val eventId: String, val reaction: TeamReactionType) : TeamCalendarEvent

    data object DismissParticipantsDialog : TeamCalendarEvent

    data object ConsumeError : TeamCalendarEvent
}

enum class TeamReactionType {
    LIKE,
    DISLIKE,
}

data class CreateEventDraft(val type: CalendarEventType, val hour: Int, val minute: Int)

sealed interface TeamCalendarUiEffect {
    data class ShowError(val message: String) : TeamCalendarUiEffect
}

data class TeamCalendarViewState(
    val selectedDate: LocalDate? = null,
    val allEvents: List<CalendarEventUiModel> = emptyList(),
    val selectedDayEvents: List<CalendarEventUiModel> = emptyList(),
    val isCurrentUserHost: Boolean = false,
    val isHostStatusResolved: Boolean = false,
    val allowedCreateEventTypes: List<CalendarEventType> = CalendarEventType.entries.filterNot { it == CalendarEventType.STREAM },
    val customEvents: List<CalendarEventUiModel> = emptyList(),
    val availabilityEvents: List<CalendarEventUiModel> = emptyList(),
    val isCreateDialogOpen: Boolean = false,
    val createDraft: CreateEventDraft = CreateEventDraft(type = CalendarEventType.TRAINING, hour = 20, minute = 0),
    val participantsDialogTitle: String? = null,
    val participantsDialogNames: List<String> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
) : BaseViewState
