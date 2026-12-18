package com.example.clubsrating.presentation.teamcalendar.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.agree
import clubsrating.composeapp.generated.resources.calendar_export_action
import clubsrating.composeapp.generated.resources.calendar_export_hint
import clubsrating.composeapp.generated.resources.calendar_participants
import clubsrating.composeapp.generated.resources.calendar_response_accepted
import clubsrating.composeapp.generated.resources.calendar_response_declined
import clubsrating.composeapp.generated.resources.calendar_response_pending
import clubsrating.composeapp.generated.resources.calendar_time
import clubsrating.composeapp.generated.resources.delete_entry
import clubsrating.composeapp.generated.resources.disagree
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.presentation.teamcalendar.CalendarEventUiModel
import com.example.clubsrating.presentation.teamcalendar.CalendarResponse
import com.example.clubsrating.presentation.teamcalendar.TeamCalendarPreviewData
import com.example.clubsrating.presentation.teamcalendar.responseFor
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
fun TeamCalendarEventCard(
    event: CalendarEventUiModel,
    currentUserId: String?,
    onAgree: () -> Unit,
    onDecline: () -> Unit,
    onShowParticipants: () -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
    isResponding: Boolean = false,
    today: LocalDate = TeamCalendarPreviewData.today,
    onExport: ((String) -> Unit)? = null,
) {
    val spacing = DimensionsImplementation.spacing
    val haptics = LocalHapticFeedback.current
    val response = event.responseFor(currentUserId)
    val title = calendarEventTypeLabel(event.type)
    val canRespond = !currentUserId.isNullOrBlank() && !isResponding

    AppCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(spacing.spacingS),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.spacingS),
            ) {
                CalendarDateBlock(date = event.date, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.spacing4XS)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(spacing.spacing3XS),
                    ) {
                        Icon(event.type.icon(), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        stringResource(Res.string.calendar_time, event.time.toString()),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        calendarEventDateLabel(event.date, today),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.focusRing(CircleShape)) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = stringResource(Res.string.delete_entry),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            ResponsePill(response)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.spacingXXS),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RsvpButton(
                    label = "${stringResource(Res.string.agree)} · ${event.likes.size}",
                    icon = Icons.Outlined.ThumbUp,
                    selected = response == CalendarResponse.ACCEPTED,
                    enabled = canRespond,
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedContentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onAgree()
                    },
                )
                RsvpButton(
                    label = "${stringResource(Res.string.disagree)} · ${event.dislikes.size}",
                    icon = Icons.Outlined.ThumbDown,
                    selected = response == CalendarResponse.DECLINED,
                    enabled = canRespond,
                    selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                    selectedContentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onDecline()
                    },
                )
                IconButton(onClick = onShowParticipants, modifier = Modifier.focusRing(CircleShape)) {
                    Icon(Icons.Outlined.Groups, contentDescription = stringResource(Res.string.calendar_participants))
                }
            }
            if (onExport != null && response == CalendarResponse.ACCEPTED) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Text(
                    stringResource(Res.string.calendar_export_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = { onExport(title) }, enabled = !isResponding, modifier = Modifier.fillMaxWidth().focusRing(CircleShape)) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        stringResource(Res.string.calendar_export_action),
                        modifier = Modifier.padding(start = spacing.spacingXXS),
                    )
                }
            }
        }
    }
}

/** The user's answer as a small tinted pill; announced politely when it changes. */
@Composable
private fun ResponsePill(response: CalendarResponse) {
    val color = when (response) {
        CalendarResponse.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
        CalendarResponse.ACCEPTED -> MaterialTheme.colorScheme.primary
        CalendarResponse.DECLINED -> MaterialTheme.colorScheme.error
    }
    Row(
        modifier = Modifier
            .semantics { liveRegion = LiveRegionMode.Polite }
            .background(color.copy(alpha = 0.12f), CircleShape)
            .padding(
                horizontal = DimensionsImplementation.spacing.spacingXS,
                vertical = DimensionsImplementation.spacing.spacing3XS,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
    ) {
        Icon(
            when (response) {
                CalendarResponse.PENDING -> Icons.Outlined.RadioButtonUnchecked
                CalendarResponse.ACCEPTED -> Icons.Outlined.CheckCircle
                CalendarResponse.DECLINED -> Icons.Outlined.Close
            },
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(16.dp),
        )
        Text(
            stringResource(
                when (response) {
                    CalendarResponse.PENDING -> Res.string.calendar_response_pending
                    CalendarResponse.ACCEPTED -> Res.string.calendar_response_accepted
                    CalendarResponse.DECLINED -> Res.string.calendar_response_declined
                },
            ),
            style = MaterialTheme.typography.labelLarge,
            color = color,
        )
    }
}

/** A wide, fully rounded answer button; filled when it is the user's current answer. */
@Composable
private fun RsvpButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    selectedContainerColor: Color,
    selectedContentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = appDesignStyle()
    val isGlass = LocalLiquidGlassEnabled.current
    val container by animateColorAsState(
        if (selected) selectedContainerColor else style.filterChipContainerColor,
        label = "RsvpContainer",
    )
    val content by animateColorAsState(
        if (selected) selectedContentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "RsvpContent",
    )
    Row(
        modifier = modifier
            .heightIn(min = RSVP_BUTTON_HEIGHT)
            .alpha(if (enabled) 1f else 0.38f)
            .clip(CircleShape)
            .background(container)
            .then(
                if (!isGlass && !selected) {
                    Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), CircleShape)
                } else {
                    Modifier
                },
            )
            .focusRing(RoundedCornerShape(12.dp)).selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = DimensionsImplementation.spacing.spacingS),
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = content,
            maxLines = 1,
        )
    }
}

private val RSVP_BUTTON_HEIGHT = 48.dp

@ComponentPreviews
@Composable
private fun TeamCalendarPendingEventPreview() {
    AppPreview { TeamCalendarEventCard(TeamCalendarPreviewData.event, "Pat", {}, {}, {}) }
}
