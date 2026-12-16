package com.example.clubsrating.components.buttons

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FilterButtonTest {
    @Test
    fun centeredChipDoesNotScroll() {
        assertEquals(0f, filterCenterScrollDistance(120, 80, 0, 320))
        assertEquals(0f, filterCenterScrollDistance(120, 81, 0, 321))
    }

    @Test
    fun scrollDirectionMovesChipsOnEitherSideTowardTheCenter() {
        assertEquals(-120f, filterCenterScrollDistance(0, 80, 0, 320))
        assertEquals(120f, filterCenterScrollDistance(240, 80, 0, 320))
    }

    @Test
    fun edgeChipsRequestScrollTowardTheNaturalBoundaries() {
        listOf(60, 81, 160).forEach { width ->
            val viewportWidth = 320
            val firstDistance = filterCenterScrollDistance(0, width, 0, viewportWidth)
            val lastDistance = filterCenterScrollDistance(viewportWidth - width, width, 0, viewportWidth)
            assertTrue(firstDistance < 0f)
            assertTrue(lastDistance > 0f)
            assertEquals(-firstDistance, lastDistance)
        }
    }

    @Test
    fun variableChipAndViewportSizesCenterWithinOnePixel() {
        listOf(240, 321, 720).forEach { viewportWidth ->
            listOf(60, 81, 160).forEach { chipWidth ->
                listOf(-50, 0, 100, 500).forEach { offset ->
                    val start = 0
                    val end = viewportWidth
                    val distance = filterCenterScrollDistance(offset, chipWidth, start, end)
                    val actualCenter = offset - distance + chipWidth / 2f
                    val expectedCenter = (start + end) / 2f
                    assertTrue(abs(actualCenter - expectedCenter) <= 1f)
                }
            }
        }
    }
}
