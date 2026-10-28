package com.example.ofcapp.presentation.teamcalendar

import com.example.ofcapp.presentation.teamcalendar.components.CalendarDateRelation
import com.example.ofcapp.presentation.teamcalendar.components.calendarDateRelation
import com.example.ofcapp.presentation.teamcalendar.components.calendarMonthCells
import com.example.ofcapp.presentation.teamcalendar.groupCalendarEvents
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TeamCalendarModelsTest {
    private val event = CalendarEventUiModel(
        id = "event",
        type = CalendarEventType.TRAINING,
        date = LocalDate(2026, 10, 28),
        time = LocalTime(20, 0),
        createdByUserId = "Host",
        likes = listOf(CalendarEventParticipantUiModel("Alex", "Alex")),
        dislikes = listOf(CalendarEventParticipantUiModel("Sam", "Sam")),
    )

    @Test
    fun responseIsDeterminedPerEventAndPlayer() {
        assertEquals(CalendarResponse.ACCEPTED, event.responseFor("Alex"))
        assertEquals(CalendarResponse.DECLINED, event.responseFor("Sam"))
        assertEquals(CalendarResponse.PENDING, event.responseFor("Pat"))
        assertEquals(CalendarResponse.PENDING, event.responseFor(null))
        assertEquals(CalendarResponse.PENDING, event.responseFor(""))
        assertEquals(CalendarResponse.PENDING, event.copy(likes = emptyList()).responseFor("Alex"))
    }

    @Test
    fun calendarCardDateLabelsUseTodayAndTomorrowOnlyForTheMatchingDates() {
        val today = LocalDate(2026, 10, 28)
        assertEquals(CalendarDateRelation.TODAY, calendarDateRelation(today, today))
        assertEquals(CalendarDateRelation.TOMORROW, calendarDateRelation(LocalDate(2026, 10, 29), today))
        assertEquals(CalendarDateRelation.OTHER, calendarDateRelation(LocalDate(2026, 10, 30), today))
    }

    @Test
    fun eventsAreSortedByDateThenTimeWithStableTies() {
        val later = event.copy(id = "later", date = LocalDate(2027, 1, 1), time = LocalTime(9, 0))
        val early = event.copy(id = "early", time = LocalTime(19, 30))
        val tie = event.copy(id = "a")
        assertEquals(
            listOf("early", "a", "event", "later"),
            sortCalendarEvents(listOf(later, event, tie, early)).map { it.id },
        )
    }

    @Test
    fun unansweredEventsComeFirstEvenIfAnsweredEventsHaveEarlierDates() {
        val accepted = event.copy(id = "accepted", date = LocalDate(2026, 10, 26))
        val declined = event.copy(
            id = "declined",
            date = LocalDate(2026, 10, 27),
            likes = emptyList(),
            dislikes = listOf(CalendarEventParticipantUiModel("Alex", "Alex")),
        )
        val pending = event.copy(id = "pending", likes = emptyList())
        val earlierPending = pending.copy(id = "earlier", time = LocalTime(19, 0))
        assertEquals(
            listOf("earlier", "pending", "accepted", "declined"),
            prioritizePendingCalendarEvents(listOf(declined, pending, accepted, earlierPending), "Alex").map { it.id },
        )
    }

    @Test
    fun answeringAndWithdrawingMoveAnEventBetweenTheTwoChronologicalGroups() {
        val first = event.copy(id = "first", likes = emptyList())
        val later = first.copy(id = "later", date = LocalDate(2026, 10, 29))
        listOf(
            first.copy(likes = listOf(CalendarEventParticipantUiModel("Alex", "Alex"))),
            first.copy(dislikes = listOf(CalendarEventParticipantUiModel("Alex", "Alex"))),
        ).forEach { answered ->
            assertEquals(
                listOf("later", "first"),
                prioritizePendingCalendarEvents(listOf(answered, later), "Alex").map { it.id },
            )
        }
        assertEquals(listOf("first", "later"), prioritizePendingCalendarEvents(listOf(later, first), "Alex").map { it.id })
        assertEquals(listOf("first", "later"), prioritizePendingCalendarEvents(listOf(later, event.copy(id = "first")), null).map { it.id })
    }

    @Test
    fun eventGroupsSeparatePendingAcceptedAndDeclinedAndSortEachChronologically() {
        val laterAccepted = event.copy(id = "later-accepted", date = LocalDate(2026, 10, 30))
        val earlierAccepted = event.copy(id = "earlier-accepted", date = LocalDate(2026, 10, 29))
        val laterPending = event.copy(id = "later-pending", likes = emptyList(), date = LocalDate(2026, 10, 30))
        val earlierPending = event.copy(id = "earlier-pending", likes = emptyList(), date = LocalDate(2026, 10, 29))
        val laterDeclined = event.copy(
            id = "later-declined",
            likes = emptyList(),
            dislikes = listOf(CalendarEventParticipantUiModel("Alex", "Alex")),
            date = LocalDate(2026, 10, 30),
        )
        val earlierDeclined = laterDeclined.copy(id = "earlier-declined", date = LocalDate(2026, 10, 29))

        val groups = groupCalendarEvents(
            listOf(laterDeclined, laterAccepted, earlierPending, earlierDeclined, laterPending, earlierAccepted),
            "Alex",
        )

        assertEquals(listOf("earlier-pending", "later-pending"), groups.pending.map { it.id })
        assertEquals(listOf("earlier-accepted", "later-accepted"), groups.accepted.map { it.id })
        assertEquals(listOf("earlier-declined", "later-declined"), groups.declined.map { it.id })
    }

    @Test
    fun creationRangeIncludesTodayAndExactlySixMonthsAhead() {
        val today = LocalDate(2026, 8, 31)
        assertEquals(LocalDate(2027, 2, 28), maxCalendarDate(today))
        assertTrue(CreateEventDraft(date = today).isValid(today))
        assertTrue(CreateEventDraft(date = LocalDate(2027, 2, 28)).isValid(today))
        assertFalse(CreateEventDraft(date = LocalDate(2027, 3, 1)).isValid(today))
        assertFalse(CreateEventDraft(date = LocalDate(2026, 8, 30)).isValid(today))
        assertFalse(CreateEventDraft().isValid(today))
        assertFalse(CreateEventDraft(date = today, hour = 24).isValid(today))
        assertFalse(CreateEventDraft(date = today, minute = 60).isValid(today))
    }

    @Test
    fun calendarUsesCompleteMondayFirstWeeksIncludingLeapDay() {
        val february = calendarMonthCells(LocalDate(2028, 2, 1))
        assertEquals(null, february.first())
        assertEquals(LocalDate(2028, 2, 1), february[1])
        assertEquals(29, february.filterNotNull().size)
        assertEquals(LocalDate(2028, 2, 29), february.filterNotNull().last())
        assertEquals(0, february.size % 7)
        val november = calendarMonthCells(LocalDate(2026, 11, 1))
        assertTrue(november.take(6).all { it == null })
        assertEquals(LocalDate(2026, 11, 1), november[6])
        assertEquals(42, november.size)
    }
}
