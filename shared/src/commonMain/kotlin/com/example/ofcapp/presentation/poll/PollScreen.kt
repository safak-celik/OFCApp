package com.example.ofcapp.presentation.poll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.components.AppStateHeader
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PollActionState
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.firebase.PollViewState
import com.example.ofcapp.presentation.previewPollState
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ScreenPreviews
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
    onNavigateToSurveyScreen: () -> Unit,
    viewModel: PollViewModel,
) {
    TrackScreenView(AnalyticsScreen.POLL)

    val state = viewModel.state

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

    PollScreenContent(state)
}

@Composable
private fun PollScreenContent(state: PollViewState) {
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

                !state.votingStatus.isVotingActive -> {
                    AppStateHeader(
                        title = stringResource(Res.string.poll_wait_host_title),
                        description = stringResource(Res.string.poll_wait_host_desc),
                        icon = Icons.Rounded.HowToVote,
                    )
                }

                !state.votingStatus.isVoteStatusResolved -> {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                    Text(stringResource(Res.string.common_loading_check_vote_status))
                }

                !state.isCurrentUserSelectedParticipant -> {
                    AppStateHeader(
                        title = stringResource(Res.string.poll_not_eligible_title),
                        description = stringResource(Res.string.poll_not_eligible_desc),
                        icon = Icons.Rounded.HowToVote,
                    )
                }
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun PollScreenPreview() {
    AppPreview { PollScreenContent(previewPollState()) }
}

@ScreenPreviews
@Composable
private fun PollScreenLoadingPreview() {
    AppPreview { PollScreenContent(previewPollState().copy(isHostStatusResolved = false)) }
}

@ScreenPreviews
@Composable
private fun PollScreenNotEligiblePreview() {
    val state = previewPollState()
    AppPreview {
        PollScreenContent(
            state.copy(
                selectedParticipants = listOf("Sam", "Jordan"),
                votingStatus = state.votingStatus.copy(isVotingActive = true),
            ),
        )
    }
}
