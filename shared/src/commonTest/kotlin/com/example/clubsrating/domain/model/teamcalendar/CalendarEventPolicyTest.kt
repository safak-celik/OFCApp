package com.example.clubsrating.domain.model.teamcalendar

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant

class CalendarEventPolicyTest {
    @Test
    fun draftDateRangeIncludesTodayAndTheSixMonthBoundaryButNotPastOrLaterDates() {
        val today = LocalDate(2026, 8, 31)
        val maxDate = CalendarEventPolicy.maxDate(today)

        assertEquals(LocalDate(2027, 2, 28), maxDate)
        assertTrue(CalendarEventPolicy.isValidDraft(today, 20, 0, today))
        assertTrue(CalendarEventPolicy.isValidDraft(maxDate, 20, 0, today))
        assertFalse(CalendarEventPolicy.isValidDraft(LocalDate(2026, 8, 30), 20, 0, today))
        assertFalse(CalendarEventPolicy.isValidDraft(LocalDate(2027, 3, 1), 20, 0, today))
    }

    @Test
    fun reactionCanSwitchBetweenLikeAndDislikeAndToggleOff() {
        val liked = toggleTeamCalendarReaction(emptyList(), emptyList(), "Alex", TeamReactionType.LIKE)
        assertEquals(listOf("Alex"), liked.likes)
        assertTrue(liked.dislikes.isEmpty())

        val unliked = toggleTeamCalendarReaction(liked.likes, liked.dislikes, "Alex", TeamReactionType.LIKE)
        assertTrue(unliked.likes.isEmpty())
        assertTrue(unliked.dislikes.isEmpty())

        val disliked = toggleTeamCalendarReaction(liked.likes, liked.dislikes, "Alex", TeamReactionType.DISLIKE)
        assertTrue(disliked.likes.isEmpty())
        assertEquals(listOf("Alex"), disliked.dislikes)

        val withdrawn = toggleTeamCalendarReaction(disliked.likes, disliked.dislikes, "Alex", TeamReactionType.DISLIKE)
        assertTrue(withdrawn.likes.isEmpty())
        assertTrue(withdrawn.dislikes.isEmpty())
    }

    private val matchDay = LocalDate(2026, 12, 16)
    private val berlin = TimeZone.of("Europe/Berlin")
    private val istanbul = TimeZone.of("Europe/Istanbul")

    private fun utc(value: String) = Instant.parse("2026-12-$value:00Z")

    @Test
    fun anEventThatHasNotStartedIsListedForAHostWhoseDeviceIsAlreadyInTheNextDay() {
        // 22:30 in Germany, 00:30 in Turkey; kick-off is at 23:00 German time.
        assertTrue(CalendarEventPolicy.isListed(matchDay, utc("16T21:30"), istanbul))
    }

    @Test
    fun thatEventIsNotDeletedEither() {
        assertFalse(CalendarEventPolicy.isDeletable(matchDay, utc("16T21:30")))
    }

    @Test
    fun anEventIsListedOnItsOwnDay() {
        assertTrue(CalendarEventPolicy.isListed(matchDay, utc("16T08:00"), berlin))
        assertTrue(CalendarEventPolicy.isListed(matchDay, utc("16T22:59"), berlin))
    }

    @Test
    fun anEventIsListedUntilItsDayIsOverInUtcToo() {
        assertTrue(CalendarEventPolicy.isListed(matchDay, utc("16T23:59"), berlin))
        assertFalse(CalendarEventPolicy.isListed(matchDay, utc("17T00:00"), berlin))
    }

    @Test
    fun aDeviceBehindUtcKeepsTheEventUntilItsOwnDayIsOver() {
        val losAngeles = TimeZone.of("America/Los_Angeles")
        assertTrue(CalendarEventPolicy.isListed(matchDay, utc("17T07:59"), losAngeles))
        assertFalse(CalendarEventPolicy.isListed(matchDay, utc("17T08:00"), losAngeles))
    }

    @Test
    fun yesterdaysEventIsHiddenButNotYetDeleted() {
        assertFalse(CalendarEventPolicy.isListed(matchDay, utc("17T10:00"), berlin))
        assertFalse(CalendarEventPolicy.isDeletable(matchDay, utc("17T10:00")))
    }

    @Test
    fun anEventIsNotDeletedWhileItsDayLastsAnywhere() {
        // In UTC-12 the 16th ends at 12:00 UTC on the 17th.
        assertFalse(CalendarEventPolicy.isDeletable(matchDay, utc("17T11:59")))
        assertFalse(CalendarEventPolicy.isDeletable(matchDay, utc("17T23:59")))
    }

    @Test
    fun anEventIsDeletedOnceItsDayIsSafelyOver() {
        assertTrue(CalendarEventPolicy.isDeletable(matchDay, utc("18T00:00")))
    }

    @Test
    fun aFutureEventIsNeverDeleted() {
        assertFalse(CalendarEventPolicy.isDeletable(LocalDate(2026, 12, 24), utc("18T00:00")))
    }
}
