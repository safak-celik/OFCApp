package com.example.clubsrating.analytics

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

/**
 * Account and team flow events with bounded metadata only: the sign-in method and a reason derived from
 * the screen's message enum (e.g. `invalid_credentials`, `network`). Never emails, names or codes.
 */
internal fun trackAuthFlow(
    event: AnalyticsEventName,
    method: AnalyticsAuthMethod? = null,
    reason: Enum<*>? = null,
) {
    val params = buildMap<String, Any> {
        if (method != null) put(AnalyticsParamKey.METHOD, method.value)
        if (reason != null) put(AnalyticsParamKey.REASON, reason.name.lowercase())
    }
    AnalyticsManager.logEvent(event, params.ifEmpty { null })
}

/** A team was opened from the team overview or switched to via the top bar. */
internal fun trackTeamSelected(source: AnalyticsSource) {
    AnalyticsManager.logEvent(TeamAnalyticsEvent.TEAM_SELECTED, mapOf(AnalyticsParamKey.SOURCE to source.value))
}
