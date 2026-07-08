package com.example.ofcapp.presentation.poll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.AppTextStyles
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
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current

    LaunchedEffect(isVotingActive) {
        if (!isVotingActive) {
            onNavigationToSummaryClick()
        }
    }

    Column(
        modifier =
        Modifier
            .fillMaxSize().padding(bottom = DimensionsImplementation.spacing.spacingS + floatingBottomBarInset),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        Text(
            text = stringResource(Res.string.poll_submit_success_title),
            style = AppTextStyles.headlineMediumBold(),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
        Text(
            text = stringResource(Res.string.poll_submit_wait_desc),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.weight(1f))
        PrimaryButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.poll_submit_wait_view_results),
            onClick = { onNavigationToSummaryClick() },
        )
        if (isHostUser) {
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
            SecondaryButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.poll_submit_wait_button_cancel_voting),
                onClick = { onCancelVoting() },
            )
        }
    }
}

@Preview
@Composable
fun PollVoteSubmittedWaitingHostPreview() {
    PollVoteSubmittedWaitingScreen(
        isVotingActive = true,
        isHostUser = true,
        onCancelVoting = {},
        onNavigationToSummaryClick = {},
    )
}

@Preview
@Composable
fun PollVoteSubmittedWaitingPlayerPreview() {
    PollVoteSubmittedWaitingScreen(
        isVotingActive = true,
        isHostUser = false,
        onCancelVoting = {},
        onNavigationToSummaryClick = {},
    )
}
