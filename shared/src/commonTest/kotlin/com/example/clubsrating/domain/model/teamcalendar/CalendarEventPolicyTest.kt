package com.example.clubsrating.domain.model.teamcalendar

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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
}
