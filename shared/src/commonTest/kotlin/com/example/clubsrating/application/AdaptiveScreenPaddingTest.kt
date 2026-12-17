package com.example.clubsrating.application

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.clubsrating.dimensions.DimensionsImplementation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AdaptiveScreenPaddingTest {
    private fun contentWidth(
        window: Int,
        max: Dp = ContentWidth.Readable,
    ): Dp = window.dp - adaptiveScreenHorizontalPadding(window.dp, max) * 2

    @Test
    fun phonesKeepTheirMargin() {
        for (window in 320..599) {
            assertEquals(DimensionsImplementation.spacing.spacingS, adaptiveScreenHorizontalPadding(window.dp))
            assertEquals(DimensionsImplementation.spacing.spacingS, adaptiveScreenHorizontalPadding(window.dp, ContentWidth.Wide))
        }
    }

    @Test
    fun aLargerWindowNeverLeavesLessRoomForTheContent() {
        for (max in listOf(ContentWidth.Readable, ContentWidth.Wide)) {
            for (window in 320 until 2000) {
                assertTrue(contentWidth(window + 1, max) >= contentWidth(window, max), "shrinks from $window to ${window + 1}")
            }
        }
    }

    @Test
    fun theContentStopsGrowingAtItsMaximumWidth() {
        assertEquals(ContentWidth.Readable, contentWidth(1280))
        assertEquals(ContentWidth.Wide, contentWidth(1600, ContentWidth.Wide))
    }
}
