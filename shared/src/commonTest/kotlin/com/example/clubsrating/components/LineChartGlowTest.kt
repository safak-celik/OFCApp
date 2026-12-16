package com.example.clubsrating.components

import androidx.compose.ui.geometry.Offset
import kotlin.test.Test
import kotlin.test.assertEquals

class LineChartGlowTest {
    @Test
    fun glowEndsAtZeroForDifferentCurveHeights() {
        assertEquals(
            listOf(Offset(10f, 20f), Offset(10f, 23.5f), Offset(10f, 200f)),
            lineGlowStopPositions(Offset(10f, 20f), zeroY = 200f, highlightHeight = 3.5f),
        )
        assertEquals(
            listOf(Offset(30f, 100f), Offset(30f, 103.5f), Offset(30f, 200f)),
            lineGlowStopPositions(Offset(30f, 100f), zeroY = 200f, highlightHeight = 3.5f),
        )
    }

    @Test
    fun highlightShrinksWhenCurveApproachesZero() {
        assertEquals(
            listOf(Offset(10f, 198f), Offset(10f, 199f), Offset(10f, 200f)),
            lineGlowStopPositions(Offset(10f, 198f), zeroY = 200f, highlightHeight = 3.5f),
        )
    }

    @Test
    fun glowCollapsesAtAndBelowZero() {
        assertEquals(
            List(3) { Offset(10f, 200f) },
            lineGlowStopPositions(Offset(10f, 200f), zeroY = 200f, highlightHeight = 3.5f),
        )
        assertEquals(
            List(3) { Offset(10f, 210f) },
            lineGlowStopPositions(Offset(10f, 210f), zeroY = 200f, highlightHeight = 3.5f),
        )
    }
}
