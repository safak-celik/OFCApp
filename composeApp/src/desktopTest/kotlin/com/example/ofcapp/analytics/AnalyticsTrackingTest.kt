package com.example.ofcapp.analytics

import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class AnalyticsTrackingTest {
    @Test
    fun currentScreenIsTrackedAfterConsentOncePerEntryNotRecomposition() {
        val recorder = AnalyticsRecorder(enabled = false)
        val visible = mutableStateOf(true)
        val count = mutableStateOf(1)
        val scene = ImageComposeScene(width = 10, height = 10) {
            if (visible.value) {
                count.value
                TrackScreenView(AnalyticsScreen.HOME)
            }
        }
        try {
            repeat(3) { scene.render() }
            assertTrue(recorder.events.isEmpty())
            AnalyticsManager.setTrackingEnabled(true)
            settle(scene)
            assertEquals(1, recorder.events.size)
            count.value++
            settle(scene)
            assertEquals(1, recorder.events.size)
            visible.value = false
            settle(scene)
            visible.value = true
            settle(scene)
            assertEquals(2, recorder.events.size)
            AnalyticsManager.setTrackingEnabled(false)
            settle(scene)
            AnalyticsManager.logEvent(FeatureAnalyticsEvent.FEEDBACK_SUBMIT_CLICKED)
            assertEquals(2, recorder.events.size)
            AnalyticsManager.setTrackingEnabled(true)
            settle(scene)
            assertEquals(3, recorder.events.size)
            assertTrue(recorder.events.all { it.first == "screen_view" && it.second == mapOf("screen_name" to "home_screen") })
        } finally {
            scene.close()
            recorder.restore()
        }
    }

    @Test
    fun bannerImpressionFollowsVisibilityNotCountOrConsentChanges() {
        val recorder = AnalyticsRecorder()
        val visible = mutableStateOf(false)
        val count = mutableStateOf(2)
        val scene = ImageComposeScene(width = 10, height = 10) {
            TrackInvitationVisibility(visible.value, AnalyticsInvitation.CALENDAR, AnalyticsSource.HOME, count.value)
        }
        try {
            settle(scene)
            assertTrue(recorder.events.isEmpty())
            visible.value = true
            settle(scene)
            count.value = 3
            settle(scene)
            assertEquals(1, recorder.events.size)
            assertEquals(2, recorder.events.single().second?.get("count"))
            visible.value = false
            settle(scene)
            visible.value = true
            settle(scene)
            assertEquals(2, recorder.events.size)
            assertEquals(3, recorder.events.last().second?.get("count"))
            AnalyticsManager.setTrackingEnabled(false)
            settle(scene)
            visible.value = false
            settle(scene)
            visible.value = true
            settle(scene)
            AnalyticsManager.setTrackingEnabled(true)
            settle(scene)
            assertEquals(2, recorder.events.size)
        } finally {
            scene.close()
            recorder.restore()
        }
    }

    private fun settle(scene: ImageComposeScene) {
        Snapshot.sendApplyNotifications()
        repeat(5) { scene.render() }
    }
}
