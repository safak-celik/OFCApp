package com.example.clubsrating.presentation.teamcalendar

import com.example.clubsrating.base.BaseEvent
import kotlinx.datetime.LocalDate

sealed interface TeamCalendarScreenEvent : BaseEvent {
    data object Initialize : TeamCalendarScreenEvent

    data object Refresh : TeamCalendarScreenEvent

    data class OpenDetails(val eventId: String) : TeamCalendarScreenEvent

    data class OpenNotificationEvent(val eventId: String) : TeamCalendarScreenEvent

    data object DismissDetails : TeamCalendarScreenEvent

    data object ConsumeNotificationEventUnavailable : TeamCalendarScreenEvent

    data class SetDraftDate(val date: LocalDate) : TeamCalendarScreenEvent

    data class OpenCreateEventSheet(val today: LocalDate) : TeamCalendarScreenEvent

    data object DismissCreateEventSheet : TeamCalendarScreenEvent

    data class SetDraftType(val type: CalendarEventType) : TeamCalendarScreenEvent

    data class SetDraftHour(val hour: Int) : TeamCalendarScreenEvent

    data class SetDraftMinute(val minute: Int) : TeamCalendarScreenEvent

    data object CreateEvent : TeamCalendarScreenEvent

    data class ToggleLike(val eventId: String) : TeamCalendarScreenEvent

    data class ToggleDislike(val eventId: String) : TeamCalendarScreenEvent

    data class RequestCalendarExport(val eventId: String, val title: String) : TeamCalendarScreenEvent

    data object CalendarExportCompleted : TeamCalendarScreenEvent

    data class CalendarExportFailed(val reason: CalendarExportFailure) : TeamCalendarScreenEvent

    data object DismissCalendarExportError : TeamCalendarScreenEvent

    data class DeleteEvent(val eventId: String) : TeamCalendarScreenEvent

    data object ConfirmDeleteEvent : TeamCalendarScreenEvent

    data object DismissDeleteEvent : TeamCalendarScreenEvent

    data class ShowParticipants(val eventId: String) : TeamCalendarScreenEvent

    data object DismissParticipantsDialog : TeamCalendarScreenEvent

    data object ConsumeError : TeamCalendarScreenEvent
}
