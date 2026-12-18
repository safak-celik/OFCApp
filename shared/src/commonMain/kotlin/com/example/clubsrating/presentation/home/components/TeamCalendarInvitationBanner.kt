package com.example.clubsrating.presentation.home.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.calendar_invitation
import clubsrating.composeapp.generated.resources.calendar_invitation_join
import com.example.clubsrating.components.NotificationBanner
import com.example.clubsrating.presentation.teamcalendar.CalendarEventUiModel
import com.example.clubsrating.presentation.teamcalendar.CalendarResponse
import com.example.clubsrating.presentation.teamcalendar.responseFor
import com.example.clubsrating.presentation.teamcalendar.sortCalendarEvents
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import kotlinx.datetime.LocalDateTime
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
        icon = Icons.Outlined.CalendarMonth,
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
