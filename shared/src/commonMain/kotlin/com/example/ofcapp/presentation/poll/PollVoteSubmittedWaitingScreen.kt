package com.example.ofcapp.presentation.poll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.PollAnalyticsEvent
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.components.AppStateHeader
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ScreenPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.poll_submit_success_title
import ofcapp.composeapp.generated.resources.poll_submit_wait_button_cancel_voting
import ofcapp.composeapp.generated.resources.poll_submit_wait_desc
import ofcapp.composeapp.generated.resources.poll_submit_wait_view_results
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
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
            SecondaryButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.poll_submit_wait_button_cancel_voting),
                onClick = onCancelVoting,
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
