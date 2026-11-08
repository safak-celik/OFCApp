package com.example.ofcapp.analytics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

@Composable
fun TrackScreenView(screen: AnalyticsScreen) {
    val isConsentGranted = AnalyticsManager.isConsentGranted
    LaunchedEffect(screen, isConsentGranted) {
        if (isConsentGranted) AnalyticsManager.logScreen(screen.value)
    }
}

fun trackInvitation(
    event: BannerAnalyticsEvent,
    kind: AnalyticsInvitation,
    source: AnalyticsSource,
    count: Int? = null,
) {
    val params = mutableMapOf<String, Any>(
        AnalyticsParamKey.KIND to kind.value,
        AnalyticsParamKey.SOURCE to source.value,
    )
    if (count != null) params[AnalyticsParamKey.COUNT] = count.coerceIn(0, 100)
    AnalyticsManager.logEvent(event, params)
}

@Composable
fun TrackInvitationVisibility(
    visible: Boolean,
    kind: AnalyticsInvitation,
    source: AnalyticsSource,
    count: Int? = null,
) {
    LaunchedEffect(visible, kind, source) {
        if (visible) trackInvitation(BannerAnalyticsEvent.SHOWN, kind, source, count)
    }
}

internal fun trackClubFilter(
    source: AnalyticsSource,
    filter: AnalyticsFilter,
    value: Enum<*>,
) {
    AnalyticsManager.logEvent(
        FeatureAnalyticsEvent.CLUB_FILTER_CHANGED,
        mapOf(
            AnalyticsParamKey.SOURCE to source.value,
            AnalyticsParamKey.FILTER to filter.value,
            AnalyticsParamKey.VALUE to value.name.lowercase(),
        ),
    )
}

internal fun trackMatchDetails(source: AnalyticsSource) {
    AnalyticsManager.logEvent(FeatureAnalyticsEvent.MATCH_DETAILS_OPENED, mapOf(AnalyticsParamKey.SOURCE to source.value))
}

internal fun trackClubSelected(source: AnalyticsSource) {
    AnalyticsManager.logEvent(FeatureAnalyticsEvent.CLUB_SELECTED, mapOf(AnalyticsParamKey.SOURCE to source.value))
}

internal fun trackClubPlayerDetailOpened(source: AnalyticsSource) {
    AnalyticsManager.logEvent(
        FeatureAnalyticsEvent.CLUB_PLAYER_DETAIL_OPENED,
        mapOf(AnalyticsParamKey.SOURCE to source.value),
    )
}

internal fun trackMatchNotificationsToggled(enabled: Boolean) {
    AnalyticsManager.logEvent(
        FeatureAnalyticsEvent.MATCH_NOTIFICATIONS_TOGGLED,
        mapOf(AnalyticsParamKey.ENABLED to enabled),
    )
}
