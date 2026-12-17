package com.example.clubsrating.feature.poll.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.poll_submit_success_title
import clubsrating.composeapp.generated.resources.poll_submit_wait_button_cancel_voting
import clubsrating.composeapp.generated.resources.poll_submit_wait_desc
import clubsrating.composeapp.generated.resources.poll_submit_wait_view_results
import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.PollAnalyticsEvent
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.application.LocalFloatingBottomBarInset
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.EndVotingConfirmationDialog
import com.example.clubsrating.components.EndVotingKind
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.components.buttons.SecondaryButton
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.dimensions.VerticalSpacerS
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

@Composable
fun PollVoteSubmittedWaitingScreen(
    isVotingActive: Boolean,
    isHostUser: Boolean,
    onCancelVoting: () -> Unit,
    onNavigationToSummaryClick: () -> Unit,
) {
    TrackScreenView(AnalyticsScreen.POLL_WAITING)

    LaunchedEffect(isVotingActive) {
        if (!isVotingActive) {
            onNavigationToSummaryClick()
        }
    }

    PollVoteSubmittedWaitingScreenContent(
        isHostUser = isHostUser,
        onCancelVoting = {
            AnalyticsManager.logEvent(PollAnalyticsEvent.FINISH_CLICKED)
            onCancelVoting()
        },
        onNavigationToSummaryClick = {
            AnalyticsManager.logEvent(PollAnalyticsEvent.SUMMARY_CLICKED)
            onNavigationToSummaryClick()
        },
    )
}

@Composable
private fun PollVoteSubmittedWaitingScreenContent(
    isHostUser: Boolean,
    onCancelVoting: () -> Unit,
    onNavigationToSummaryClick: () -> Unit,
) {
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current
    var isConfirmingEnd by remember { mutableStateOf(false) }
    if (isConfirmingEnd) {
        EndVotingConfirmationDialog(
            kind = EndVotingKind.POLL,
            onConfirm = onCancelVoting,
            onDismiss = { isConfirmingEnd = false },
        )
    }
    Column(
        modifier =
        Modifier
            .fillMaxSize()
            .padding(bottom = DimensionsImplementation.spacing.spacingS + floatingBottomBarInset),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        Box(
            modifier = Modifier.weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(top = DimensionsImplementation.spacing.spacingS),
            contentAlignment = Alignment.Center,
        ) {
            AppStateHeader(
                title = stringResource(Res.string.poll_submit_success_title),
                description = stringResource(Res.string.poll_submit_wait_desc),
                icon = Icons.Rounded.CheckCircle,
            )
        }
        PrimaryButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.poll_submit_wait_view_results),
            onClick = onNavigationToSummaryClick,
        )
        if (isHostUser) {
            VerticalSpacerS()
            SecondaryButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.poll_submit_wait_button_cancel_voting),
                onClick = { isConfirmingEnd = true },
            )
        }
    }
}

@ScreenPreviews
@Composable
fun PollVoteSubmittedWaitingHostPreview() {
    AppPreview {
        PollVoteSubmittedWaitingScreenContent(
            isHostUser = true,
            onCancelVoting = {},
            onNavigationToSummaryClick = {},
        )
    }
}

@ScreenPreviews
@Composable
fun PollVoteSubmittedWaitingPlayerPreview() {
    AppPreview {
        PollVoteSubmittedWaitingScreenContent(
            isHostUser = false,
            onCancelVoting = {},
            onNavigationToSummaryClick = {},
        )
    }
}
