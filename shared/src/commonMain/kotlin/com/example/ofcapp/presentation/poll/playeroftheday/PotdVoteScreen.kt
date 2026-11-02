package com.example.ofcapp.presentation.poll.playeroftheday

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.PotdAnalyticsEvent
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.components.PlayerSelectionCard
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PotdAction
import com.example.ofcapp.firebase.PotdActionState
import com.example.ofcapp.firebase.PotdEvent
import com.example.ofcapp.firebase.PotdViewModel
import com.example.ofcapp.firebase.PotdViewState
import com.example.ofcapp.presentation.previewPotdState
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import com.example.ofcapp.utils.preview.ScreenPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.potd_vote_submit_button
import ofcapp.composeapp.generated.resources.potd_vote_submit_loading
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

    PotdVoteScreenContent(state) {
        if (it == PotdEvent.SubmitVote) AnalyticsManager.logEvent(PotdAnalyticsEvent.VOTE_SUBMIT_CLICKED)
        viewModel.onEvent(it)
    }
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
                contentPadding = PaddingValues(bottom = floatingBottomBarInset),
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
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
                }
                item {
                    if (isSubmitLoading) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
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
