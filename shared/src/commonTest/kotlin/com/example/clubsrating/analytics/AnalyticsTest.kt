package com.example.clubsrating.analytics

import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AnalyticsTest {
    @Test
    fun consentGatesScreensAndBothEventOverloadsWithoutReplayingActions() {
        val recorder = AnalyticsRecorder(enabled = false)
        try {
            AnalyticsManager.logScreen(AnalyticsScreen.HOME.value)
            AnalyticsManager.logEvent(AuthAnalyticsEvent.REGISTER_SUBMIT_CLICKED)
            AnalyticsManager.logEvent("example_event")
            assertTrue(recorder.events.isEmpty())
            AnalyticsManager.setTrackingEnabled(true)
            assertTrue(recorder.events.isEmpty())
            AnalyticsManager.logEvent(AuthAnalyticsEvent.REGISTER_SUCCEEDED)
            AnalyticsManager.setTrackingEnabled(false)
            AnalyticsManager.logEvent(AuthAnalyticsEvent.REGISTER_SUCCEEDED)
            assertEquals(listOf(AuthAnalyticsEvent.REGISTER_SUCCEEDED.value), recorder.events.map { it.first })
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun schemaNamesAreUniqueAndFirebaseCompatible() {
        val events: List<AnalyticsEventName> =
            AuthAnalyticsEvent.entries + PollAnalyticsEvent.entries + PotdAnalyticsEvent.entries +
                SettingsAnalyticsEvent.entries + TeamCalendarAnalyticsEvent.entries +
                BannerAnalyticsEvent.entries + FeatureAnalyticsEvent.entries + TeamAnalyticsEvent.entries
        assertEquals(events.size, events.map { it.value }.toSet().size)
        assertTrue(events.all { it.value.matches(Regex("[a-z][a-z0-9_]{0,39}")) })
        assertEquals(AnalyticsScreen.entries.size, AnalyticsScreen.entries.map { it.value }.toSet().size)
    }

    @Test
    fun feedbackInteractionEventsRespectConsentAndDoNotIncludePayloads() {
        val recorder = AnalyticsRecorder(enabled = false)
        try {
            AnalyticsManager.logEvent(SettingsAnalyticsEvent.FEEDBACK_OPENED)
            AnalyticsManager.logEvent(FeatureAnalyticsEvent.FEEDBACK_CLOSE_CLICKED)
            assertTrue(recorder.events.isEmpty())

            AnalyticsManager.setTrackingEnabled(true)
            AnalyticsManager.logEvent(SettingsAnalyticsEvent.FEEDBACK_OPENED)
            AnalyticsManager.logEvent(FeatureAnalyticsEvent.FEEDBACK_CLOSE_CLICKED)
            assertEquals(
                listOf<Pair<String, Map<String, Any>?>>(
                    "settings_feedback_opened" to null,
                    "feedback_close_clicked" to null,
                ),
                recorder.events,
            )
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun invitationAndFilterPayloadsContainOnlyBoundedMetadata() {
        val recorder = AnalyticsRecorder()
        try {
            trackInvitation(BannerAnalyticsEvent.SHOWN, AnalyticsInvitation.CALENDAR, AnalyticsSource.HOME, Int.MAX_VALUE)
            assertEquals(
                mapOf("kind" to "calendar", "source" to "home", "count" to 100),
                recorder.events.single().second,
            )
            trackInvitation(BannerAnalyticsEvent.DISMISSED, AnalyticsInvitation.POLL, AnalyticsSource.NAVIGATION)
            assertEquals(mapOf("kind" to "poll", "source" to "navigation"), recorder.events.last().second)
            trackClubFilter(AnalyticsSource.OWN_CLUB, AnalyticsFilter.MATCH_TYPE, ProClubMatchType.LEAGUE)
            assertEquals(mapOf("source" to "own_club", "filter" to "match_type", "value" to "league"), recorder.events.last().second)
            trackClubSelected(AnalyticsSource.CLUB_DETAILS)
            assertEquals(
                mapOf("source" to "club_details"),
                recorder.events.last().second,
            )
            trackClubPlayerDetailOpened(AnalyticsSource.OWN_CLUB)
            assertEquals(
                FeatureAnalyticsEvent.CLUB_PLAYER_DETAIL_OPENED.value,
                recorder.events.last().first,
            )
            assertEquals(mapOf("source" to "own_club"), recorder.events.last().second)
            trackMatchNotificationsToggled(enabled = true)
            assertEquals(
                FeatureAnalyticsEvent.MATCH_NOTIFICATIONS_TOGGLED.value to mapOf("enabled" to true),
                recorder.events.last(),
            )
        } finally {
            recorder.restore()
        }
    }
}
