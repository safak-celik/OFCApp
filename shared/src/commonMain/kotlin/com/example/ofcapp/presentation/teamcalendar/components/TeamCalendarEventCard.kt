package com.example.ofcapp.presentation.teamcalendar.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.AppCard
import com.example.ofcapp.components.appGlassPalette
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.presentation.teamcalendar.CalendarEventUiModel
import com.example.ofcapp.presentation.teamcalendar.CalendarResponse
import com.example.ofcapp.presentation.teamcalendar.TeamCalendarPreviewData
import com.example.ofcapp.presentation.teamcalendar.responseFor
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import kotlinx.datetime.LocalDate
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.agree
import ofcapp.composeapp.generated.resources.calendar_export_action
import ofcapp.composeapp.generated.resources.calendar_export_hint
import ofcapp.composeapp.generated.resources.calendar_participants
import ofcapp.composeapp.generated.resources.calendar_response_accepted
import ofcapp.composeapp.generated.resources.calendar_response_declined
import ofcapp.composeapp.generated.resources.calendar_response_pending
import ofcapp.composeapp.generated.resources.calendar_time
import ofcapp.composeapp.generated.resources.delete_entry
import ofcapp.composeapp.generated.resources.disagree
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
    val response = event.responseFor(currentUserId)
    val title = calendarEventTypeLabel(event.type)
    val responseColor = when (response) {
        CalendarResponse.PENDING -> MaterialTheme.colorScheme.onSurfaceVariant
        CalendarResponse.ACCEPTED -> MaterialTheme.colorScheme.primary
        CalendarResponse.DECLINED -> MaterialTheme.colorScheme.error
    }

    AppCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(spacing.spacingS),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing.spacingS),
            ) {
                Box(
                    modifier = Modifier.size(44.dp)
                        .background(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.shapes.medium),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(event.type.icon(), contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        calendarEventDateLabel(event.date, today),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = stringResource(Res.string.delete_entry),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.Outlined.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    stringResource(Res.string.calendar_time, event.time.toString()),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            Row(
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    when (response) {
                        CalendarResponse.PENDING -> Icons.Outlined.RadioButtonUnchecked
                        CalendarResponse.ACCEPTED -> Icons.Outlined.CheckCircle
                        CalendarResponse.DECLINED -> Icons.Outlined.Close
                    },
                    contentDescription = null,
                    tint = responseColor,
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
                    color = responseColor,
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val glass = appGlassPalette()
                val glassContainerColor = glass.containerColor.copy(alpha = 0.48f)
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FilterChip(
                        selected = response == CalendarResponse.ACCEPTED,
                        onClick = onAgree,
                        enabled = !currentUserId.isNullOrBlank() && !isResponding,
                        colors = if (glass.isEnabled) {
                            FilterChipDefaults.filterChipColors(containerColor = glassContainerColor)
                        } else {
                            FilterChipDefaults.filterChipColors()
                        },
                        label = {
                            Text(
                                "${stringResource(Res.string.agree)} · ${event.likes.size}",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        leadingIcon = { Icon(Icons.Outlined.ThumbUp, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    )
                    FilterChip(
                        selected = response == CalendarResponse.DECLINED,
                        onClick = onDecline,
                        enabled = !currentUserId.isNullOrBlank() && !isResponding,
                        colors = if (glass.isEnabled) {
                            FilterChipDefaults.filterChipColors(
                                containerColor = glassContainerColor,
                                selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        } else {
                            FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.errorContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onErrorContainer,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        },
                        label = {
                            Text(
                                "${stringResource(Res.string.disagree)} · ${event.dislikes.size}",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                        leadingIcon = { Icon(Icons.Outlined.ThumbDown, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    )
                }
                IconButton(onClick = onShowParticipants) {
                    Icon(Icons.Outlined.Groups, contentDescription = stringResource(Res.string.calendar_participants))
                }
            }
            if (onExport != null && response == CalendarResponse.ACCEPTED) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    stringResource(Res.string.calendar_export_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(onClick = { onExport(title) }, enabled = !isResponding, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(stringResource(Res.string.calendar_export_action), modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun TeamCalendarPendingEventPreview() {
    AppPreview { TeamCalendarEventCard(TeamCalendarPreviewData.event, "Pat", {}, {}, {}) }
}
