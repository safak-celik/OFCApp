package com.example.clubsrating.presentation.teamcalendar.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.calendar_event_details
import clubsrating.composeapp.generated.resources.calendar_response_accepted
import clubsrating.composeapp.generated.resources.calendar_response_declined
import clubsrating.composeapp.generated.resources.calendar_time
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.presentation.teamcalendar.CalendarEventUiModel
import com.example.clubsrating.presentation.teamcalendar.CalendarResponse
import com.example.clubsrating.presentation.teamcalendar.TeamCalendarPreviewData
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import kotlinx.datetime.LocalDate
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
                .focusRing(RoundedCornerShape(12.dp)).clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(Res.string.calendar_event_details),
                    onClick = onClick,
                )
                .padding(spacing.spacingS),
            horizontalArrangement = Arrangement.spacedBy(spacing.spacingS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CalendarDateBlock(
                date = event.date,
                tint = if (accepted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                size = 48.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing4XS),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = event.type.icon(),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        calendarEventTypeLabel(event.type),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                }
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
