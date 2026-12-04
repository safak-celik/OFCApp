package com.example.ofcapp.presentation.summary.components

import com.example.ofcapp.components.applyChartPointLimit
import com.example.ofcapp.components.shouldShowChartPointMarkers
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
}
