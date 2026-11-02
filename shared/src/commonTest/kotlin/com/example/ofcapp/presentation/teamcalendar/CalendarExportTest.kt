package com.example.ofcapp.presentation.teamcalendar

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class CalendarExportTest {
    private val event = CalendarEventUiModel(
        id = "event",
        type = CalendarEventType.TRAINING,
        date = LocalDate(2026, 10, 28),
        time = LocalTime(23, 30),
        createdByUserId = "Host",
        likes = listOf(CalendarEventParticipantUiModel("Alex", "Alex")),
        dislikes = listOf(CalendarEventParticipantUiModel("Sam", "Sam")),
    )

    @Test
    fun exportRequiresCurrentConfirmedAcceptance() {
        val state = TeamCalendarScreenViewState(currentUserId = "Alex", allEvents = listOf(event))
        assertEquals(event, state.exportableEvent("event"))
        assertNull(state.copy(currentUserId = "Sam").exportableEvent("event"))
        assertNull(state.copy(currentUserId = "Pat").exportableEvent("event"))
        assertNull(state.copy(currentUserId = null).exportableEvent("event"))
        assertNull(state.copy(pendingReactionIds = setOf("event")).exportableEvent("event"))
        assertNull(state.copy(allEvents = emptyList()).exportableEvent("event"))
        assertNull(state.exportableEvent("missing"))
    }

    @Test
    fun exportUsesEventTimeAndDeviceTimeZoneAndSpansMidnight() {
        val zone = TimeZone.of("Europe/Berlin")
        val export = event.toCalendarExport("Training", zone)
        assertEquals("Training", export.title)
        assertEquals(zone.id, export.timeZoneId)
        assertEquals(LocalDateTime(2026, 10, 28, 23, 30).toInstant(zone).toEpochMilliseconds(), export.startMillis)
        assertEquals(LocalDateTime(2026, 10, 29, 0, 30).toInstant(zone).toEpochMilliseconds(), export.endMillis)
    }

    @Test
    fun nonexistentTimeIsRejectedAndDurationRemainsOneHourAcrossClockChange() {
        val zone = TimeZone.of("Europe/Berlin")
        val gap = event.copy(date = LocalDate(2026, 3, 29), time = LocalTime(2, 30))
        assertFailsWith<IllegalArgumentException> { gap.toCalendarExport("Training", zone) }
        val beforeGap = gap.copy(time = LocalTime(1, 30)).toCalendarExport("Training", zone)
        assertEquals(3_600_000L, beforeGap.endMillis - beforeGap.startMillis)
        assertEquals(LocalDateTime(2026, 3, 29, 3, 30).toInstant(zone).toEpochMilliseconds(), beforeGap.endMillis)
        val overlap = event.copy(date = LocalDate(2026, 10, 25), time = LocalTime(2, 30)).toCalendarExport("Training", zone)
        assertEquals(3_600_000L, overlap.endMillis - overlap.startMillis)
    }
}
