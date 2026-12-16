package com.example.clubsrating.notifications

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FavoriteMatchNotificationNavigationTest {
    @AfterTest
    fun clearPendingNavigation() {
        FavoriteMatchNotificationNavigation.pending.value?.let { FavoriteMatchNotificationNavigation.consume(it.requestId) }
    }

    @Test
    fun targetIsRetainedUntilNavigationConsumesIt() {
        assertTrue(FavoriteMatchNotificationNavigation.openClub("100", "common-gen5", "First FC"))
        val target = assertNotNull(FavoriteMatchNotificationNavigation.pending.value)
        assertEquals("100", target.clubId)
        FavoriteMatchNotificationNavigation.consume("unrelated")
        assertEquals(target, FavoriteMatchNotificationNavigation.pending.value)
        FavoriteMatchNotificationNavigation.consume(target.requestId)
        assertNull(FavoriteMatchNotificationNavigation.pending.value)
    }

    @Test
    fun consumingAnOlderTapDoesNotDropANewerNotification() {
        FavoriteMatchNotificationNavigation.openClub("100", "common-gen5", "First FC")
        val first = assertNotNull(FavoriteMatchNotificationNavigation.pending.value)
        FavoriteMatchNotificationNavigation.openClub("200", "nx", "Second FC")
        FavoriteMatchNotificationNavigation.consume(first.requestId)
        assertEquals("200", FavoriteMatchNotificationNavigation.pending.value?.clubId)
    }

    @Test
    fun malformedTargetsAreRejectedWithoutOverwritingAValidPendingTarget() {
        FavoriteMatchNotificationNavigation.openClub("100", "common-gen5", "First FC")
        val valid = FavoriteMatchNotificationNavigation.pending.value
        assertFalse(FavoriteMatchNotificationNavigation.openClub("../100", "common-gen5", "First FC"))
        assertFalse(FavoriteMatchNotificationNavigation.openClub("100", "unknown", "First FC"))
        assertFalse(FavoriteMatchNotificationNavigation.openClub("100", "common-gen5", ""))
        assertEquals(valid, FavoriteMatchNotificationNavigation.pending.value)
    }
}
