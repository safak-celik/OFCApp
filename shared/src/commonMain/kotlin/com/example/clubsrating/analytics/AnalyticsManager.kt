package com.example.clubsrating.analytics

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.clubsrating.demo.DemoTeam
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.analytics.analytics

object AnalyticsManager {
    private const val SCREEN_VIEW_EVENT = "screen_view"
    private const val SCREEN_NAME_PARAM = "screen_name"
    internal var isConsentGranted: Boolean by mutableStateOf(false)
        private set
    internal var eventLogger: (String, Map<String, Any>?) -> Unit = { name, params ->
        Firebase.analytics.logEvent(name = name, parameters = params)
    }

    // The SDK's own collection (first_open, sessions, device data) is off by default in AndroidManifest/Info.plist
    // and only switched on here, so nothing is collected before the user agreed.
    internal var collectionSwitch: (Boolean) -> Unit = { enabled -> Firebase.analytics.setAnalyticsCollectionEnabled(enabled) }

    fun setTrackingEnabled(enabled: Boolean) {
        isConsentGranted = enabled
    }

    /** Applies the user's analytics decision to the app's events and to the Firebase SDK's automatic collection. */
    fun applyConsent(enabled: Boolean) {
        setTrackingEnabled(enabled)
        collectionSwitch(enabled)
    }

    fun logScreen(screenName: String) {
        if (!isConsentGranted || DemoTeam.isSession) return

        val normalizedScreenName = screenName.trim()
        if (normalizedScreenName.isEmpty()) return

        eventLogger(SCREEN_VIEW_EVENT, mapOf(SCREEN_NAME_PARAM to normalizedScreenName))
    }

    fun logEvent(
        eventName: String,
        params: Map<String, Any>? = null,
    ) {
        if (!isConsentGranted || DemoTeam.isSession) return

        val normalizedEventName = eventName.trim()
        if (normalizedEventName.isEmpty()) return

        val normalizedParams =
            params
                ?.filterKeys { it.isNotBlank() }
                ?.mapValues { (_, value) ->
                    when (value) {
                        is String,
                        is Long,
                        is Double,
                        is Int,
                        is Float,
                        is Boolean,
                        -> value
                        else -> value.toString()
                    }
                }

        eventLogger(normalizedEventName, normalizedParams)
    }

    fun logEvent(
        eventName: AnalyticsEventName,
        params: Map<String, Any>? = null,
    ) {
        logEvent(eventName = eventName.value, params = params)
    }
}
