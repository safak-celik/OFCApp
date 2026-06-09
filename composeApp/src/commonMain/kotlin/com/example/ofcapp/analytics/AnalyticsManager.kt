package com.example.ofcapp.analytics

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.analytics.analytics

object AnalyticsManager {
    private const val SCREEN_VIEW_EVENT = "screen_view"
    private const val SCREEN_NAME_PARAM = "screen_name"
    private var isTrackingEnabled: Boolean = false

    fun setTrackingEnabled(enabled: Boolean) {
        isTrackingEnabled = enabled
    }

    fun logScreen(screenName: String) {
        if (!isTrackingEnabled) return

        val normalizedScreenName = screenName.trim()
        if (normalizedScreenName.isEmpty()) return

        Firebase.analytics.logEvent(
            name = SCREEN_VIEW_EVENT,
            parameters = mapOf(SCREEN_NAME_PARAM to normalizedScreenName),
        )
    }

    fun logEvent(
        eventName: String,
        params: Map<String, Any>? = null,
    ) {
        if (!isTrackingEnabled) return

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

        Firebase.analytics.logEvent(
            name = normalizedEventName,
            parameters = normalizedParams,
        )
    }

    fun logEvent(
        eventName: AnalyticsEventName,
        params: Map<String, Any>? = null,
    ) {
        logEvent(eventName = eventName.value, params = params)
    }
}
