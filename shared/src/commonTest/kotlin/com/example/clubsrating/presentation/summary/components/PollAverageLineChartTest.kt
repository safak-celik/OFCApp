package com.example.clubsrating.presentation.summary.components

import androidx.compose.ui.geometry.Offset
import com.example.clubsrating.components.applyChartPointLimit
import com.example.clubsrating.components.findNearestLineChartPointIndex
import com.example.clubsrating.components.shouldShowChartPointMarkers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PollAverageLineChartTest {
    @Test
    fun pointMarkersUseVisibleCountAndInclusiveTwentyPointThreshold() {
        assertTrue(shouldShowChartPointMarkers(1, alwaysShow = false))
        assertTrue(shouldShowChartPointMarkers(19, alwaysShow = false))
        assertTrue(shouldShowChartPointMarkers(20, alwaysShow = false))
        assertFalse(shouldShowChartPointMarkers(21, alwaysShow = false))
        assertTrue(shouldShowChartPointMarkers(20, alwaysShow = true))
    }

    @Test
    fun filteringUsesRecentPointsAndUpdatesMarkerVisibility() {
        val allPoints = (1..25).toList()
        val fivePoints = applyChartPointLimit(allPoints, 5)
        val twentyPoints = applyChartPointLimit(allPoints, 20)
        val restoredPoints = applyChartPointLimit(allPoints, null)

        assertEquals((21..25).toList(), fivePoints)
        assertTrue(shouldShowChartPointMarkers(fivePoints.size, alwaysShow = false))
        assertEquals((6..25).toList(), twentyPoints)
        assertTrue(shouldShowChartPointMarkers(twentyPoints.size, alwaysShow = false))
        assertEquals(allPoints, restoredPoints)
        assertFalse(shouldShowChartPointMarkers(restoredPoints.size, alwaysShow = false))
    }

    @Test
    fun tappingSelectsNearestPointOnlyWithinHitRadius() {
        val pointOffsets = listOf(Offset(10f, 20f), Offset(80f, 20f))

        assertEquals(
            1,
            findNearestLineChartPointIndex(
                pointOffsets = pointOffsets,
                tapOffset = Offset(65f, 20f),
                hitRadius = 24f,
            ),
        )
        assertEquals(
            null,
            findNearestLineChartPointIndex(
                pointOffsets = pointOffsets,
                tapOffset = Offset(40f, 20f),
                hitRadius = 15f,
            ),
        )
    }
}
