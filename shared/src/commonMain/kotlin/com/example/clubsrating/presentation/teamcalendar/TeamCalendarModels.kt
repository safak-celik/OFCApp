package com.example.clubsrating.presentation.teamcalendar

import com.example.clubsrating.domain.model.teamcalendar.CalendarEventPolicy
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

enum class CalendarEventType {
    STREAM,
    FRIENDLY_MATCH,
    TRAINING,
    LEAGUE_MATCH,
    PLAY_OFFS,
    TOURNAMENT,
}

data class CalendarEventParticipantUiModel(val userId: String, val userName: String)

data class CalendarEventUiModel(
    val id: String,
    val type: CalendarEventType,
    val date: LocalDate,
    val time: LocalTime,
    val createdByUserId: String,
    val likes: List<CalendarEventParticipantUiModel>,
    val dislikes: List<CalendarEventParticipantUiModel>,
)

enum class CalendarResponse {
    PENDING,
    ACCEPTED,
    DECLINED,
}

enum class CalendarExportFailure {
    UNAVAILABLE,
    INVALID_TIME,
    PLATFORM_ERROR,
}

data class CalendarEventGroups(
    val pending: List<CalendarEventUiModel>,
    val accepted: List<CalendarEventUiModel>,
    val declined: List<CalendarEventUiModel>,
)

fun CalendarEventUiModel.responseFor(userId: String?): CalendarResponse = when {
    userId.isNullOrBlank() -> CalendarResponse.PENDING
    likes.any { it.userId == userId } -> CalendarResponse.ACCEPTED
    dislikes.any { it.userId == userId } -> CalendarResponse.DECLINED
    else -> CalendarResponse.PENDING
}

fun groupCalendarEvents(
    events: List<CalendarEventUiModel>,
    userId: String?,
): CalendarEventGroups {
    val sortedEvents = sortCalendarEvents(events)
    return CalendarEventGroups(
        pending = sortedEvents.filter { it.responseFor(userId) == CalendarResponse.PENDING },
        accepted = sortedEvents.filter { it.responseFor(userId) == CalendarResponse.ACCEPTED },
        declined = sortedEvents.filter { it.responseFor(userId) == CalendarResponse.DECLINED },
    )
}

internal fun sortCalendarEvents(events: List<CalendarEventUiModel>): List<CalendarEventUiModel> =
    events.sortedWith(compareBy({ it.date }, { it.time }, { it.id }))

fun prioritizePendingCalendarEvents(
    events: List<CalendarEventUiModel>,
    userId: String?,
): List<CalendarEventUiModel> =
    events.sortedWith(compareBy({ it.responseFor(userId) != CalendarResponse.PENDING }, { it.date }, { it.time }, { it.id }))

internal fun maxCalendarDate(today: LocalDate): LocalDate = CalendarEventPolicy.maxDate(today)

internal fun CreateEventDraft.isValid(today: LocalDate): Boolean = CalendarEventPolicy.isValidDraft(date, hour, minute, today)
