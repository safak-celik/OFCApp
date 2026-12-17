package com.example.clubsrating.feature.clubstats.domain.policy

import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.feature.clubstats.domain.model.FavoriteMatchSubscription
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MatchSubscriptionPolicyTest {
    private val club = ClubDefinition("first", "900", "common-gen5", "First FC")
    private val own = FavoriteMatchSubscription("900", "common-gen5", "First FC", "existing")
    private val other = FavoriteMatchSubscription("901", "common-gen5", "Other FC", "from-other-device")

    private fun change(
        current: List<FavoriteMatchSubscription>,
        enabled: Boolean,
        target: ClubDefinition = club,
    ) = MatchSubscriptionPolicy.withSubscription(current, target, enabled) { "new" }

    @Test
    fun enablingAClubKeepsTheSubscriptionMadeOnAnotherDevice() {
        assertEquals(listOf(other, own.copy(activationId = "new")), change(listOf(other), enabled = true))
    }

    @Test
    fun disablingAClubKeepsTheSubscriptionMadeOnAnotherDevice() {
        assertEquals(listOf(other), change(listOf(own, other), enabled = false))
    }

    @Test
    fun enablingASubscribedClubKeepsItsActivationId() {
        assertEquals(listOf(own), change(listOf(own), enabled = true))
        assertEquals(listOf(own), change(listOf(own), enabled = true, target = club.copy(platform = "COMMON-GEN5")))
    }

    @Test
    fun disablingAClubThatIsNotSubscribedChangesNothing() {
        assertEquals(listOf(other), change(listOf(other), enabled = false))
        assertTrue(change(emptyList(), enabled = false).isEmpty())
    }

    @Test
    fun aThirdSubscriptionIsRejected() {
        val full = listOf(other, other.copy(clubId = "902"))
        assertFailsWith<IllegalStateException> { change(full, enabled = true) }
    }

    @Test
    fun anInvalidClubIsRejected() {
        assertFailsWith<IllegalArgumentException> { change(emptyList(), enabled = true, target = club.copy(eaClubId = "abc")) }
        assertFailsWith<IllegalArgumentException> { change(emptyList(), enabled = true, target = club.copy(platform = "pc")) }
        assertFailsWith<IllegalArgumentException> { change(emptyList(), enabled = true, target = club.copy(displayName = " ")) }
    }
}
