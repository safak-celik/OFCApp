package com.example.clubsrating.presentation.home

import com.example.clubsrating.presentation.home.components.calendarInvitationCount
import com.example.clubsrating.presentation.home.components.pendingCalendarEventIds
import com.example.clubsrating.presentation.teamcalendar.CalendarEventParticipantUiModel
import com.example.clubsrating.presentation.teamcalendar.CalendarEventType
import com.example.clubsrating.presentation.teamcalendar.CalendarEventUiModel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TeamCalendarInvitationTest {
    private val now = LocalDateTime(2026, 10, 28, 19, 0)
    private val player = CalendarEventParticipantUiModel("Alex", "Alex")
    private val event = CalendarEventUiModel(
        id = "training",
        type = CalendarEventType.TRAINING,
        date = LocalDate(2026, 10, 28),
        time = LocalTime(20, 0),
        createdByUserId = "Host",
        likes = emptyList(),
        dislikes = emptyList(),
    )

    @Test
    fun onlyUnansweredEventsInviteTheCurrentPlayer() {
        val events = listOf(
            event,
            event.copy(id = "accepted", likes = listOf(player)),
            event.copy(id = "declined", dislikes = listOf(player)),
            event.copy(id = "other-player", likes = listOf(CalendarEventParticipantUiModel("Sam", "Sam"))),
        )
        assertEquals(setOf("training", "other-player"), pendingCalendarEventIds(events, "Alex", now))
        assertTrue(pendingCalendarEventIds(events, "", now).isEmpty())
        assertTrue(pendingCalendarEventIds(events, "  ", now).isEmpty())
    }

    @Test
    fun pastDatesAndStartedEventsAreExcludedWithoutWaitingForRepositoryUpdates() {
        val events = listOf(
            event.copy(id = "yesterday", date = LocalDate(2026, 10, 27)),
            event.copy(id = "earlier-today", time = LocalTime(18, 59)),
            event.copy(id = "starting-now", time = LocalTime(19, 0)),
            event.copy(id = "next-minute", time = LocalTime(19, 1)),
            event.copy(id = "tomorrow", date = LocalDate(2026, 10, 29), time = LocalTime(0, 0)),
        )
        assertEquals(setOf("next-minute", "tomorrow"), pendingCalendarEventIds(events, "Alex", now))
        assertTrue(pendingCalendarEventIds(listOf(event), "Alex", LocalDateTime(2026, 10, 29, 0, 0)).isEmpty())
    }

    @Test
    fun dismissingCurrentEventsStaysDismissedWhenEventsAreAnsweredOrRemoved() {
        val dismissedIds = setOf("first", "second")
        assertEquals(2, calendarInvitationCount(dismissedIds, emptySet()))
        assertEquals(0, calendarInvitationCount(dismissedIds, dismissedIds))
        assertEquals(0, calendarInvitationCount(setOf("second"), dismissedIds))
        assertEquals(0, calendarInvitationCount(emptySet(), dismissedIds))
    }

    @Test
    fun newEventsInviteAgainWithTheTotalNumberOfOutstandingResponses() {
        val dismissedIds = setOf("first", "second")
        val pendingIds = setOf("second", "new")
        assertEquals(2, calendarInvitationCount(pendingIds, dismissedIds))
        assertEquals(0, calendarInvitationCount(pendingIds, dismissedIds + pendingIds))
        assertEquals(2, calendarInvitationCount(pendingIds, emptySet()))
    }

    @Test
    fun answeringAndRevokingAResponseUpdateTheInvitationImmediately() {
        assertEquals(setOf("training"), pendingCalendarEventIds(listOf(event), "Alex", now))
        assertTrue(pendingCalendarEventIds(listOf(event.copy(likes = listOf(player))), "Alex", now).isEmpty())
        assertTrue(pendingCalendarEventIds(listOf(event.copy(dislikes = listOf(player))), "Alex", now).isEmpty())
        assertEquals(setOf("training"), pendingCalendarEventIds(listOf(event), "Alex", now))
    }
}
