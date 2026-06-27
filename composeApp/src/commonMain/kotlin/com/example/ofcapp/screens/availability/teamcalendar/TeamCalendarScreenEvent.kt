package com.example.ofcapp.screens.availability.teamcalendar

import com.example.ofcapp.base.BaseEvent
import kotlinx.datetime.LocalDate

sealed interface TeamCalendarScreenEvent : BaseEvent {
    data object Initialize : TeamCalendarScreenEvent

    data object Refresh : TeamCalendarScreenEvent

    data class SelectDate(val date: LocalDate) : TeamCalendarScreenEvent

    data object OpenCreateEventDialog : TeamCalendarScreenEvent

    data object DismissCreateEventDialog : TeamCalendarScreenEvent

    data class SetDraftType(val type: CalendarEventType) : TeamCalendarScreenEvent

    data class SetDraftHour(val hour: Int) : TeamCalendarScreenEvent

    data class SetDraftMinute(val minute: Int) : TeamCalendarScreenEvent

    data object CreateEventForSelectedDate : TeamCalendarScreenEvent

    data class ToggleLike(val eventId: String) : TeamCalendarScreenEvent

    data class ToggleDislike(val eventId: String) : TeamCalendarScreenEvent

    data class DeleteEvent(val eventId: String) : TeamCalendarScreenEvent

    data class ShowParticipants(val eventId: String, val reaction: TeamReactionType) : TeamCalendarScreenEvent

    data object DismissParticipantsDialog : TeamCalendarScreenEvent

    data object ConsumeError : TeamCalendarScreenEvent
}

enum class TeamReactionType {
    LIKE,
    DISLIKE,
}
