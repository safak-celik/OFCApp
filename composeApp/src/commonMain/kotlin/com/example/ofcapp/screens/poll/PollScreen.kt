package com.example.ofcapp.screens.poll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.PollAnalyticsEvent
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PollAction
import com.example.ofcapp.firebase.PollActionState
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollViewModel
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.common_loading_check_host
import ofcapp.composeapp.generated.resources.common_loading_check_vote_status
import ofcapp.composeapp.generated.resources.poll_not_eligible_desc
import ofcapp.composeapp.generated.resources.poll_not_eligible_title
import ofcapp.composeapp.generated.resources.poll_wait_host_desc
import ofcapp.composeapp.generated.resources.poll_wait_host_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun PollScreen(
    onNavigateToParticipantSelection: () -> Unit,
    onNavigateToSurveyScreen: () -> Unit,
    viewModel: PollViewModel,
) {
    TrackScreenView(AnalyticsScreen.POLL)

    val state = viewModel.state

    val isResetLoading =
        state.actionState is PollActionState.Loading &&
            state.actionState.action == PollAction.RESET_RATINGS

    LaunchedEffect(state.actionState) {
        when (state.actionState) {
            is PollActionState.Success -> {
                viewModel.onEvent(PollEvent.ConsumeActionState)
            }

            is PollActionState.Failure -> {
                viewModel.onEvent(PollEvent.ConsumeActionState)
            }

            else -> Unit
        }
    }

    // Alle Nutzer (inkl. Host) gehen bei aktiver Runde zur Abstimmung, wenn sie noch nicht abgestimmt haben.
    LaunchedEffect(
        state.votingStatus.isVotingActive,
        state.votingStatus.hasUserVoted,
        state.isCurrentUserSelectedParticipant,
    ) {
        if (state.votingStatus.isVotingActive && !state.votingStatus.hasUserVoted && state.isCurrentUserSelectedParticipant) {
            onNavigateToSurveyScreen()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier =
            Modifier
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            when {
                !state.isHostStatusResolved -> {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                    Text(stringResource(Res.string.common_loading_check_host))
                }

                !state.votingStatus.isVotingActive && state.isCurrentUserHost -> {
                    PollHostControlScreen(
                        isResetLoading = isResetLoading,
                        onOpenParticipantSelection = {
                            AnalyticsManager.logEvent(PollAnalyticsEvent.PARTICIPANT_SELECTION_OPENED)
                            onNavigateToParticipantSelection()
                        },
                        onResetRatings = { viewModel.onEvent(PollEvent.ResetAllRatingsAsHost) },
                    )
                }

                !state.votingStatus.isVotingActive -> {
                    Text(
                        stringResource(Res.string.poll_wait_host_title),
                        style = MaterialTheme.typography.headlineLarge,
                    )
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                    Text(
                        stringResource(Res.string.poll_wait_host_desc),
                        textAlign = TextAlign.Center,
                    )
                }

                !state.votingStatus.isVoteStatusResolved -> {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                    Text(stringResource(Res.string.common_loading_check_vote_status))
                }

                !state.isCurrentUserSelectedParticipant -> {
                    Text(
                        stringResource(Res.string.poll_not_eligible_title),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                    Text(stringResource(Res.string.poll_not_eligible_desc))
                }
            }
        }
    }
}

@Preview
@Composable
private fun PollVoteSubmittedWaitingScreenPreView() {
    Surface {
        PollVoteSubmittedWaitingScreen(
            isHostUser = true,
            time = 100,
            onCancelVoting = {},
            onNavigationToSummaryClick = {},
        )
    }
}

@Preview
@Composable
private fun PollHostControlScreenPreview() {
    Surface {
        PollHostControlScreen(
            isResetLoading = false,
            onOpenParticipantSelection = {},
            onResetRatings = {},
        )
    }
}
