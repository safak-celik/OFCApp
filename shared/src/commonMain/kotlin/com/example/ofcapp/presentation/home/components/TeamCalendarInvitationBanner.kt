package com.example.ofcapp.presentation.home.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.NotificationBanner
import com.example.ofcapp.presentation.teamcalendar.CalendarEventUiModel
import com.example.ofcapp.presentation.teamcalendar.CalendarResponse
import com.example.ofcapp.presentation.teamcalendar.responseFor
import com.example.ofcapp.presentation.teamcalendar.sortCalendarEvents
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import kotlinx.datetime.LocalDateTime
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.calendar_invitation
import ofcapp.composeapp.generated.resources.calendar_invitation_join
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

internal fun pendingCalendarEventIds(
    events: List<CalendarEventUiModel>,
    playerName: String,
    now: LocalDateTime,
): Set<String> = if (playerName.isBlank()) {
    emptySet()
} else {
    events.filter { event ->
        LocalDateTime(event.date, event.time) > now && event.responseFor(playerName) == CalendarResponse.PENDING
    }.mapTo(mutableSetOf()) { it.id }
}

internal fun upcomingAcceptedCalendarEvents(
    events: List<CalendarEventUiModel>,
    playerName: String,
    now: LocalDateTime,
): List<CalendarEventUiModel> = if (playerName.isBlank()) {
    emptyList()
} else {
    sortCalendarEvents(
        events.filter { event ->
            LocalDateTime(event.date, event.time) > now && event.responseFor(playerName) == CalendarResponse.ACCEPTED
        },
    )
}

internal fun calendarInvitationCount(
    pendingEventIds: Set<String>,
    dismissedEventIds: Set<String>,
): Int = if (pendingEventIds.any { it !in dismissedEventIds }) pendingEventIds.size else 0

@Composable
internal fun TeamCalendarInvitationBanner(
    pendingEventCount: Int,
    onJoin: () -> Unit,
    onDismiss: () -> Unit,
) {
    NotificationBanner(
        message = pluralStringResource(Res.plurals.calendar_invitation, pendingEventCount, pendingEventCount),
        actionLabel = stringResource(Res.string.calendar_invitation_join),
        onAction = onJoin,
        onDismiss = onDismiss,
        shadowElevation = 0.dp,
    )
}

@ComponentPreviews
@Composable
private fun TeamCalendarInvitationPreview() {
    AppPreview { TeamCalendarInvitationBanner(1, onJoin = {}, onDismiss = {}) }
}

@ComponentPreviews
@Composable
private fun TeamCalendarInvitationsPreview() {
    AppPreview { TeamCalendarInvitationBanner(3, onJoin = {}, onDismiss = {}) }
}
