package com.example.ofcapp.presentation.teamcalendar.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ofcapp.presentation.teamcalendar.CalendarEventParticipantUiModel
import com.example.ofcapp.presentation.teamcalendar.CalendarEventType
import com.example.ofcapp.presentation.teamcalendar.CalendarEventUiModel
import com.example.ofcapp.presentation.teamcalendar.TeamCalendarPreviewData
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ScreenPreviews
import kotlinx.datetime.LocalDate
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.button_close
import ofcapp.composeapp.generated.resources.calendar_accepted_count
import ofcapp.composeapp.generated.resources.calendar_declined_count
import ofcapp.composeapp.generated.resources.calendar_participants
import ofcapp.composeapp.generated.resources.calendar_time
import ofcapp.composeapp.generated.resources.no_entries
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun TeamCalendarParticipantsDialog(
    event: CalendarEventUiModel,
    onDismiss: () -> Unit,
    today: LocalDate = TeamCalendarPreviewData.today,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        TeamCalendarParticipantsContent(event = event, onDismiss = onDismiss, today = today)
    }
}

@Composable
internal fun TeamCalendarParticipantsContent(
    event: CalendarEventUiModel,
    onDismiss: () -> Unit,
    today: LocalDate = TeamCalendarPreviewData.today,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
) {
    val title = stringResource(Res.string.calendar_participants)
    BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.widthIn(max = minOf(maxWidth * 0.94f, 520.dp)).fillMaxWidth()
                .heightIn(max = maxHeight * 0.88f).then(modifier)
                .semantics { paneTitle = title },
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ParticipantsHeader(
                    type = event.type,
                    dateLabel = calendarEventDateLabel(event.date, today),
                    timeLabel = stringResource(Res.string.calendar_time, event.time.toString()),
                    title = title,
                    onDismiss = onDismiss,
                )
                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(scrollState)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    ParticipantsSection(
                        title = stringResource(Res.string.calendar_accepted_count, event.likes.size),
                        participants = event.likes,
                        accepted = true,
                    )
                    ParticipantsSection(
                        title = stringResource(Res.string.calendar_declined_count, event.dislikes.size),
                        participants = event.dislikes,
                        accepted = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun ParticipantsHeader(
    type: CalendarEventType,
    dateLabel: String,
    timeLabel: String,
    title: String,
    onDismiss: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = stringResource(Res.string.button_close))
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(type.icon(), contentDescription = null, modifier = Modifier.size(24.dp))
                Text(calendarEventTypeLabel(type), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            }
            Text(
                "$dateLabel · $timeLabel",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun ParticipantsSection(
    title: String,
    participants: List<CalendarEventParticipantUiModel>,
    accepted: Boolean,
) {
    val statusColor = if (accepted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    val statusIcon = if (accepted) Icons.Rounded.Check else Icons.Rounded.Close
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(statusIcon, contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = statusColor)
        }
        if (participants.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Text(
                    stringResource(Res.string.no_entries),
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            participants.forEach { participant ->
                key(participant.userId) {
                    ParticipantRow(name = participant.userName, accepted = accepted)
                }
            }
        }
    }
}

@Composable
private fun ParticipantRow(
    name: String,
    accepted: Boolean,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                color = if (accepted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                contentColor = if (accepted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
            Text(name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Icon(
                if (accepted) Icons.Rounded.Check else Icons.Rounded.Close,
                contentDescription = null,
                tint = if (accepted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@ScreenPreviews
@Composable
private fun TeamCalendarParticipantsPreview() {
    AppPreview { TeamCalendarParticipantsContent(TeamCalendarPreviewData.event, onDismiss = {}) }
}

@ScreenPreviews
@Composable
private fun TeamCalendarParticipantsEmptyPreview() {
    AppPreview {
        TeamCalendarParticipantsContent(TeamCalendarPreviewData.event.copy(likes = emptyList(), dislikes = emptyList()), onDismiss = {})
    }
}

@ScreenPreviews
@Composable
private fun TeamCalendarParticipantsLongListPreview() {
    AppPreview {
        TeamCalendarParticipantsContent(
            TeamCalendarPreviewData.event.copy(likes = List(20) { CalendarEventParticipantUiModel("player-$it", "Spieler ${it + 1}") }),
            onDismiss = {},
        )
    }
}
