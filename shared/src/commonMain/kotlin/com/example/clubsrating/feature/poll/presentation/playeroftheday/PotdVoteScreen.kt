package com.example.clubsrating.feature.poll.presentation.playeroftheday

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.potd_vote_submit_button
import clubsrating.composeapp.generated.resources.potd_vote_submit_loading
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.application.LocalFloatingBottomBarInset
import com.example.clubsrating.components.PlayerSelectionCard
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.dimensions.VerticalSpacerXS
import com.example.clubsrating.presentation.previewPotdState
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

@Composable
fun PotdVoteScreen(
    onNavigateToSummaryScreen: () -> Unit,
    viewModel: PotdViewModel,
) {
    TrackScreenView(AnalyticsScreen.POTD_VOTE)
    val state = viewModel.state

    LaunchedEffect(state.actionState) {
        when (val actionState = state.actionState) {
            is PotdActionState.Success -> {
                when (actionState.action) {
                    PotdAction.SUBMIT_VOTE -> {
                        viewModel.onEvent(PotdEvent.ConsumeActionState)
                    }

                    PotdAction.END_POTD -> {
                        viewModel.onEvent(PotdEvent.ConsumeActionState)
                    }

                    else -> Unit
                }
            }

            is PotdActionState.Failure -> {
                when (actionState.action) {
                    PotdAction.SUBMIT_VOTE,
                    PotdAction.END_POTD,
                    -> {
                        viewModel.onEvent(PotdEvent.ConsumeActionState)
                    }

                    else -> Unit
                }
            }

            else -> Unit
        }
    }

    LaunchedEffect(state.isVotingActive, state.hasUserVoted) {
        if (!state.isVotingActive || state.hasUserVoted) {
            onNavigateToSummaryScreen()
        }
    }

    PotdVoteScreenContent(state, viewModel::onEvent)
}

@Composable
private fun PotdVoteScreenContent(
    state: PotdViewState,
    onEvent: (PotdEvent) -> Unit,
) {
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current
    val selectedCandidate = state.selectedCandidate
    val sortedCandidates = remember(state.voteCandidates) { state.voteCandidates.sortedBy { it.lowercase() } }
    val isSubmitLoading = state.actionState is PotdActionState.Loading && state.actionState.action == PotdAction.SUBMIT_VOTE
    val isEndLoading = state.actionState is PotdActionState.Loading && state.actionState.action == PotdAction.END_POTD

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(bottom = DimensionsImplementation.spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(
                    top = DimensionsImplementation.spacing.spacingS,
                    bottom = floatingBottomBarInset,
                ),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
            ) {
                items(
                    items = sortedCandidates,
                    key = { it },
                    contentType = { "potd_vote_candidate" },
                ) { candidate ->
                    PotdVoteCandidateItem(
                        candidate = candidate,
                        isSelected = selectedCandidate == candidate,
                        onSelect = { onEvent(PotdEvent.SelectCandidate(candidate)) },
                    )
                }
                item {
                    VerticalSpacerXS()
                }
                item {
                    if (isSubmitLoading) {
                        CircularProgressIndicator()
                        VerticalSpacerXS()
                    }

                    PrimaryButton(
                        text =
                        if (isSubmitLoading) {
                            stringResource(Res.string.potd_vote_submit_loading)
                        } else {
                            stringResource(Res.string.potd_vote_submit_button)
                        },
                        onClick = { onEvent(PotdEvent.SubmitVote) },
                        enabled = !isSubmitLoading && !isEndLoading && state.canSubmitVote,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun PotdVoteCandidateItem(
    candidate: String,
    isSelected: Boolean,
    onSelect: () -> Unit,
) {
    PlayerSelectionCard(
        playerName = candidate,
        isSelected = isSelected,
        onClick = onSelect,
        singleSelection = true,
    )
}

@ComponentPreviews
@Composable
private fun PotdVoteCandidateItemSelectedPreview() {
    AppPreview {
        PotdVoteCandidateItem(
            candidate = "Alex",
            isSelected = true,
            onSelect = {},
        )
    }
}

@ComponentPreviews
@Composable
private fun PotdVoteCandidateItemUnselectedPreview() {
    AppPreview {
        PotdVoteCandidateItem(
            candidate = "Sam",
            isSelected = false,
            onSelect = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun PotdVoteScreenPreview() {
    AppPreview { PotdVoteScreenContent(previewPotdState(), {}) }
}

@ScreenPreviews
@Composable
private fun PotdVoteSubmittingPreview() {
    AppPreview { PotdVoteScreenContent(previewPotdState().copy(actionState = PotdActionState.Loading(PotdAction.SUBMIT_VOTE)), {}) }
}
