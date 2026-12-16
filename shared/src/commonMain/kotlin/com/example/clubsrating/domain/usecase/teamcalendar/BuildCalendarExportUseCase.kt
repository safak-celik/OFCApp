package com.example.clubsrating.domain.usecase.teamcalendar

import com.example.clubsrating.domain.model.teamcalendar.CalendarExportData
import com.example.clubsrating.domain.model.teamcalendar.CalendarExportPreparation
import com.example.clubsrating.domain.model.teamcalendar.TeamCalendarEvent
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration.Companion.hours

class BuildCalendarExportUseCase {
    operator fun invoke(
        event: TeamCalendarEvent?,
        currentUserId: String?,
        isReactionPending: Boolean,
        title: String,
        timeZone: TimeZone,
    ): CalendarExportPreparation {
        if (
            event == null ||
            isReactionPending ||
            currentUserId.isNullOrBlank() ||
            currentUserId !in event.likes
        ) {
            return CalendarExportPreparation.Unavailable
        }

        val localStart = runCatching { LocalDateTime(event.date, LocalTime(event.hour, event.minute)) }.getOrNull()
            ?: return CalendarExportPreparation.InvalidLocalTime
        val start = runCatching { localStart.toInstant(timeZone) }.getOrNull()
            ?: return CalendarExportPreparation.InvalidLocalTime
        if (start.toLocalDateTime(timeZone) != localStart) {
            return CalendarExportPreparation.InvalidLocalTime
        }
        return CalendarExportPreparation.Ready(
            CalendarExportData(
                title = title,
                startMillis = start.toEpochMilliseconds(),
                endMillis = (start + 1.hours).toEpochMilliseconds(),
                timeZoneId = timeZone.id,
            ),
        )
    }
}
