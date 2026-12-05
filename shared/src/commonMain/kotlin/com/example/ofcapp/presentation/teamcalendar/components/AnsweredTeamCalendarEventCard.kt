package com.example.ofcapp.presentation.teamcalendar.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.AppCard
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.presentation.teamcalendar.CalendarEventUiModel
import com.example.ofcapp.presentation.teamcalendar.CalendarResponse
import com.example.ofcapp.presentation.teamcalendar.TeamCalendarPreviewData
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import kotlinx.datetime.LocalDate
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.calendar_event_details
import ofcapp.composeapp.generated.resources.calendar_response_accepted
import ofcapp.composeapp.generated.resources.calendar_response_declined
import ofcapp.composeapp.generated.resources.calendar_time
import org.jetbrains.compose.resources.stringResource

@Composable
fun AnsweredTeamCalendarEventCard(
    event: CalendarEventUiModel,
    response: CalendarResponse,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = TeamCalendarPreviewData.today,
) {
    require(response != CalendarResponse.PENDING) { "An answered event requires an accepted or declined response." }
    val accepted = response == CalendarResponse.ACCEPTED
    val spacing = DimensionsImplementation.spacing
    AppCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(Res.string.calendar_event_details),
                    onClick = onClick,
                )
                .padding(spacing.spacingS),
            horizontalArrangement = Arrangement.spacedBy(spacing.spacingS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = event.type.icon(),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        calendarEventTypeLabel(event.type),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                Text(
                    "${calendarEventDateLabel(event.date, today)} · ${stringResource(Res.string.calendar_time, event.time.toString())}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier.size(32.dp).background(
                    if (accepted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                    MaterialTheme.shapes.small,
                ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (accepted) Icons.Rounded.Check else Icons.Rounded.Close,
                    contentDescription = stringResource(
                        if (accepted) Res.string.calendar_response_accepted else Res.string.calendar_response_declined,
                    ),
                    tint = if (accepted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun TeamCalendarAcceptedEventPreview() {
    AppPreview { AnsweredTeamCalendarEventCard(TeamCalendarPreviewData.event, CalendarResponse.ACCEPTED, {}) }
}

@ComponentPreviews
@Composable
private fun TeamCalendarDeclinedEventPreview() {
    AppPreview { AnsweredTeamCalendarEventCard(TeamCalendarPreviewData.event, CalendarResponse.DECLINED, {}) }
}
