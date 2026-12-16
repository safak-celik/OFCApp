package com.example.clubsrating.feature.poll.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.common_loading_check_host
import clubsrating.composeapp.generated.resources.common_loading_check_vote_status
import clubsrating.composeapp.generated.resources.poll_not_eligible_desc
import clubsrating.composeapp.generated.resources.poll_not_eligible_title
import clubsrating.composeapp.generated.resources.poll_wait_host_desc
import clubsrating.composeapp.generated.resources.poll_wait_host_title
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.dimensions.VerticalSpacerXXS
import com.example.clubsrating.presentation.previewPollState
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

@Composable
fun PollScreen(
    onNavigateToSurveyScreen: () -> Unit,
    viewModel: PollViewModel,
) {
    TrackScreenView(AnalyticsScreen.POLL)

    val state by remember(viewModel) {
        derivedStateOf {
            viewModel.state.toPollScreenUiState()
        }
    }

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
        state.isVotingActive,
        state.hasUserVoted,
        state.isCurrentUserSelectedParticipant,
    ) {
        if (state.isVotingActive && !state.hasUserVoted && state.isCurrentUserSelectedParticipant) {
            onNavigateToSurveyScreen()
        }
    }

    PollScreenContent(state)
}

@Composable
private fun PollScreenContent(state: PollScreenUiState) {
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
                    VerticalSpacerXXS()
                    Text(stringResource(Res.string.common_loading_check_host))
                }

                !state.isVotingActive -> {
                    AppStateHeader(
                        title = stringResource(Res.string.poll_wait_host_title),
                        description = stringResource(Res.string.poll_wait_host_desc),
                        icon = Icons.Rounded.HowToVote,
                    )
                }

                !state.isVoteStatusResolved -> {
                    CircularProgressIndicator()
                    VerticalSpacerXXS()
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
    AppPreview { PollScreenContent(previewPollState().toPollScreenUiState()) }
}

@ScreenPreviews
@Composable
private fun PollScreenLoadingPreview() {
    AppPreview { PollScreenContent(previewPollState().copy(isHostStatusResolved = false).toPollScreenUiState()) }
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
            ).toPollScreenUiState(),
        )
    }
}
