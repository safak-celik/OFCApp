package com.example.ofcapp.analytics

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.ofcapp.demo.DemoTeam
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

    fun setTrackingEnabled(enabled: Boolean) {
        isConsentGranted = enabled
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
                ?.mapValues { [_, value] ->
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
