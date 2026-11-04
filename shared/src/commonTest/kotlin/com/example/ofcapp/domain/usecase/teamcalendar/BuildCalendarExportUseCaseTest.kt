package com.example.ofcapp.domain.usecase.teamcalendar

import com.example.ofcapp.domain.model.teamcalendar.CalendarEventType
import com.example.ofcapp.domain.model.teamcalendar.CalendarExportPreparation
import com.example.ofcapp.domain.model.teamcalendar.TeamCalendarEvent
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class BuildCalendarExportUseCaseTest {
    private val useCase = BuildCalendarExportUseCase()

    @Test
    fun buildsAnExportOnlyForAnAcceptedEventWithNoPendingReaction() {
        val zone = TimeZone.of("Europe/Berlin")
        val result = useCase(
            event = event(date = LocalDate(2026, 10, 28), hour = 23, minute = 30, likes = listOf("Alex")),
            currentUserId = "Alex",
            isReactionPending = false,
            title = "Training",
            timeZone = zone,
        )

        val export = assertIs<CalendarExportPreparation.Ready>(result).export
        assertEquals("Training", export.title)
        assertEquals(zone.id, export.timeZoneId)
        assertEquals(LocalDateTime(2026, 10, 28, 23, 30).toInstant(zone).toEpochMilliseconds(), export.startMillis)
        assertEquals(LocalDateTime(2026, 10, 29, 0, 30).toInstant(zone).toEpochMilliseconds(), export.endMillis)
    }

    @Test
    fun rejectsMissingUnacceptedOrPendingEvents() {
        assertEquals(
            CalendarExportPreparation.Unavailable,
            useCase(null, "Alex", false, "Training", TimeZone.UTC),
        )
        assertEquals(
            CalendarExportPreparation.Unavailable,
            useCase(event(), "Alex", false, "Training", TimeZone.UTC),
        )
        assertEquals(
            CalendarExportPreparation.Unavailable,
            useCase(event(likes = listOf("Alex")), "Alex", true, "Training", TimeZone.UTC),
        )
    }

    @Test
    fun rejectsNonexistentLocalTimesButKeepsOneHourDurationAcrossClockChanges() {
        val zone = TimeZone.of("Europe/Berlin")
        val gapDate = LocalDate(2026, 3, 29)
        assertEquals(
            CalendarExportPreparation.InvalidLocalTime,
            useCase(event(gapDate, 2, 30, listOf("Alex")), "Alex", false, "Training", zone),
        )

        val beforeGap = assertIs<CalendarExportPreparation.Ready>(
            useCase(event(gapDate, 1, 30, listOf("Alex")), "Alex", false, "Training", zone),
        ).export
        assertEquals(3_600_000L, beforeGap.endMillis - beforeGap.startMillis)
        assertEquals(LocalDateTime(2026, 3, 29, 3, 30).toInstant(zone).toEpochMilliseconds(), beforeGap.endMillis)

        val overlap = assertIs<CalendarExportPreparation.Ready>(
            useCase(event(LocalDate(2026, 10, 25), 2, 30, listOf("Alex")), "Alex", false, "Training", zone),
        ).export
        assertEquals(3_600_000L, overlap.endMillis - overlap.startMillis)
    }

    private fun event(
        date: LocalDate = LocalDate(2026, 10, 28),
        hour: Int = 20,
        minute: Int = 0,
        likes: List<String> = emptyList(),
    ) = TeamCalendarEvent(
        id = "event",
        type = CalendarEventType.TRAINING,
        date = date,
        hour = hour,
        minute = minute,
        createdByUserId = "Host",
        createdAtMs = 0L,
        likes = likes,
        dislikes = emptyList(),
    )
}
