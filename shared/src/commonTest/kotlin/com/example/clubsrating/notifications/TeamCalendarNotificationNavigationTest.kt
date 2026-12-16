package com.example.clubsrating.notifications

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TeamCalendarNotificationNavigationTest {
    @AfterTest
    fun clearPending() {
        TeamCalendarNotificationNavigation.pending.value?.let { TeamCalendarNotificationNavigation.consume(it.requestId) }
    }

    @Test
    fun targetSurvivesUntilConsumedAndNewerTapsAreNotLost() {
        assertTrue(TeamCalendarNotificationNavigation.openEvent("pt_common-gen5_1", "event-1"))
        val first = assertNotNull(TeamCalendarNotificationNavigation.pending.value)
        assertTrue(TeamCalendarNotificationNavigation.openEvent("pt_nx_2", "event-2"))
        TeamCalendarNotificationNavigation.consume(first.requestId)
        val second = assertNotNull(TeamCalendarNotificationNavigation.pending.value)
        assertEquals("pt_nx_2", second.teamId)
        assertEquals("event-2", second.eventId)
        TeamCalendarNotificationNavigation.consume(second.requestId)
        assertNull(TeamCalendarNotificationNavigation.pending.value)
    }

    @Test
    fun invalidTargetDoesNotReplaceValidPendingTarget() {
        assertTrue(TeamCalendarNotificationNavigation.openEvent("pt_common-gen4_123", "valid"))
        val target = TeamCalendarNotificationNavigation.pending.value
        assertFalse(TeamCalendarNotificationNavigation.openEvent("../team", "event"))
        assertFalse(TeamCalendarNotificationNavigation.openEvent("pt_nx_1", "../event"))
        assertFalse(TeamCalendarNotificationNavigation.openEvent("pt_nx_1", ""))
        assertEquals(target, TeamCalendarNotificationNavigation.pending.value)
    }
}
