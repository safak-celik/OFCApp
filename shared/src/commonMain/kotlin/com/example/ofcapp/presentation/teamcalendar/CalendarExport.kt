package com.example.ofcapp.presentation.teamcalendar

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.hours

internal data class CalendarExportEvent(val title: String, val startMillis: Long, val endMillis: Long, val timeZoneId: String)

internal fun CalendarEventUiModel.toCalendarExport(
    title: String,
    timeZone: TimeZone,
): CalendarExportEvent {
    val localStart = LocalDateTime(date, time)
    val start = localStart.toInstant(timeZone)
    require(start.toLocalDateTime(timeZone) == localStart) { "Invalid local event time" }
    return CalendarExportEvent(
        title = title,
        startMillis = start.toEpochMilliseconds(),
        endMillis = (start + 1.hours).toEpochMilliseconds(),
        timeZoneId = timeZone.id,
    )
}

internal fun TeamCalendarScreenViewState.exportableEvent(eventId: String): CalendarEventUiModel? = allEvents.firstOrNull {
    it.id == eventId && it.id !in pendingReactionIds && it.responseFor(currentUserId) == CalendarResponse.ACCEPTED
}

@Composable
internal expect fun rememberCalendarExporter(): ((CalendarExportEvent) -> Unit)?
