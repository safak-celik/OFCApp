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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.application.withAdditionalBottomPadding
import com.example.ofcapp.components.PlayerSelectionCard
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PotdAction
import com.example.ofcapp.firebase.PotdActionState
import com.example.ofcapp.firebase.PotdEvent
import com.example.ofcapp.firebase.PotdViewModel
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.potd_vote_submit_button
import ofcapp.composeapp.generated.resources.potd_vote_submit_loading
import org.jetbrains.compose.resources.stringResource

@Composable
fun PotdVoteScreen(
    onNavigateToSummaryScreen: () -> Unit,
    viewModel: PotdViewModel,
) {
    val state = viewModel.state
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current
    val selectedCandidate = state.selectedCandidate

    val isSubmitLoading =
        state.actionState is PotdActionState.Loading &&
            state.actionState.action == PotdAction.SUBMIT_VOTE
    val isEndLoading =
        state.actionState is PotdActionState.Loading &&
            state.actionState.action == PotdAction.END_POTD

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
                contentPadding = PaddingValues(vertical = DimensionsImplementation.spacing.spacingXXS)
                    .withAdditionalBottomPadding(floatingBottomBarInset),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
            ) {
                items(
                    items = state.voteCandidates.sortedBy { it.lowercase() },
                    key = { it },
                    contentType = { "potd_vote_candidate" },
                ) { candidate ->
                    PotdVoteCandidateItem(
                        candidate = candidate,
                        isSelected = selectedCandidate == candidate,
                        onSelect = { viewModel.onEvent(PotdEvent.SelectCandidate(candidate)) },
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
                        onClick = { viewModel.onEvent(PotdEvent.SubmitVote) },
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

@Preview
@Composable
private fun PotdVoteCandidateItemSelectedPreview() {
    PotdVoteCandidateItem(
        candidate = "Safak",
        isSelected = true,
        onSelect = {},
    )
}

@Preview
@Composable
private fun PotdVoteCandidateItemUnselectedPreview() {
    PotdVoteCandidateItem(
        candidate = "Ahmet",
        isSelected = false,
        onSelect = {},
    )
}
