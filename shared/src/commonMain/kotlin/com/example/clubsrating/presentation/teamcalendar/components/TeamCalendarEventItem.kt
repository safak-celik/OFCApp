package com.example.clubsrating.presentation.teamcalendar.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.clubsrating.presentation.teamcalendar.CalendarEventUiModel
import com.example.clubsrating.presentation.teamcalendar.CalendarResponse
import com.example.clubsrating.presentation.teamcalendar.TeamCalendarPreviewData
import com.example.clubsrating.presentation.teamcalendar.responseFor
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import kotlinx.datetime.LocalDate

@Composable
fun TeamCalendarEventItem(
    event: CalendarEventUiModel,
    currentUserId: String?,
    onAgree: () -> Unit,
    onDecline: () -> Unit,
    onShowParticipants: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier,
    onDelete: (() -> Unit)? = null,
    isResponding: Boolean = false,
    today: LocalDate = TeamCalendarPreviewData.today,
) {
    AnimatedContent(
        targetState = event.responseFor(currentUserId),
        modifier = modifier.fillMaxWidth(),
        transitionSpec = {
            (fadeIn(tween(180)) togetherWith fadeOut(tween(120)))
                .using(SizeTransform(clip = true, sizeAnimationSpec = { _, _ -> tween(300) }))
        },
        label = "calendar-event-response",
    ) { response ->
        if (response == CalendarResponse.PENDING) {
            TeamCalendarEventCard(
                event = event,
                currentUserId = currentUserId,
                onAgree = onAgree,
                onDecline = onDecline,
                onShowParticipants = onShowParticipants,
                onDelete = onDelete,
                isResponding = isResponding,
                today = today,
            )
        } else {
            AnsweredTeamCalendarEventCard(
                event = event,
                response = response,
                onClick = onOpenDetails,
                today = today,
            )
        }
    }
}

@ComponentPreviews
@Composable
private fun TeamCalendarPendingEventItemPreview() {
    AppPreview { TeamCalendarEventItem(TeamCalendarPreviewData.event, "Pat", {}, {}, {}, {}) }
}

@ComponentPreviews
@Composable
private fun TeamCalendarAcceptedEventItemPreview() {
    AppPreview { TeamCalendarEventItem(TeamCalendarPreviewData.event, "Alex", {}, {}, {}, {}) }
}

@ComponentPreviews
@Composable
private fun TeamCalendarDeclinedEventItemPreview() {
    AppPreview { TeamCalendarEventItem(TeamCalendarPreviewData.event, "Jordan", {}, {}, {}, {}) }
}
