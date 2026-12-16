package com.example.clubsrating.analytics

internal class AnalyticsRecorder(enabled: Boolean = true) {
    private val previousLogger = AnalyticsManager.eventLogger
    private val previousEnabled = AnalyticsManager.isConsentGranted
    val events = mutableListOf<Pair<String, Map<String, Any>?>>()

    init {
        AnalyticsManager.eventLogger = { name, params -> events += name to params }
        AnalyticsManager.setTrackingEnabled(enabled)
    }

    fun restore() {
        AnalyticsManager.setTrackingEnabled(previousEnabled)
        AnalyticsManager.eventLogger = previousLogger
    }
}
