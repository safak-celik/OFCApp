package com.example.clubsrating.components.tour

import androidx.compose.ui.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TourTargetRegistryTest {
    private val registry = TourTargetRegistry()
    private val target = TourTarget.POLL_PARTICIPANTS

    @Test
    fun theBoundsOfATargetCoverAllItsParts() {
        registry.update(target, part = 0, owner = "count", bounds = Rect(10f, 100f, 300f, 150f))
        registry.update(target, part = 1, owner = "sam", bounds = Rect(5f, 160f, 310f, 220f))
        registry.update(target, part = 2, owner = "kim", bounds = Rect(5f, 230f, 310f, 290f))
        assertEquals(Rect(5f, 100f, 310f, 290f), registry.boundsOf(target))
    }

    @Test
    fun partsThatAreNotVisibleAreLeftOut() {
        registry.update(target, part = 0, owner = "count", bounds = Rect(10f, 100f, 300f, 150f))
        registry.update(target, part = 1, owner = "sam", bounds = Rect.Zero)
        assertEquals(Rect(10f, 100f, 300f, 150f), registry.boundsOf(target))
    }

    @Test
    fun otherTargetsDoNotCount() {
        registry.update(TourTarget.POLL_START_BUTTON, part = 0, owner = "button", bounds = Rect(0f, 0f, 50f, 50f))
        assertNull(registry.boundsOf(target))
    }

    @Test
    fun aPartIsOnlyRemovedByTheElementThatRegisteredItLast() {
        val old = Any()
        val new = Any()
        registry.update(target, part = 0, owner = old, bounds = Rect(0f, 0f, 10f, 10f))
        registry.update(target, part = 0, owner = new, bounds = Rect(0f, 0f, 20f, 20f))
        registry.remove(target, part = 0, owner = old)
        assertEquals(Rect(0f, 0f, 20f, 20f), registry.boundsOf(target))
        registry.remove(target, part = 0, owner = new)
        assertNull(registry.boundsOf(target))
    }
}
