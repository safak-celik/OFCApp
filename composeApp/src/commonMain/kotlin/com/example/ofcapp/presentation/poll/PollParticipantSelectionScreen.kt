package com.example.ofcapp.presentation.poll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.application.withAdditionalBottomPadding
import com.example.ofcapp.components.PlayerSelectionCard
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SelectableButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PollAction
import com.example.ofcapp.firebase.PollActionState
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.firebase.PollViewState
import com.example.ofcapp.presentation.previewPollState
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import com.example.ofcapp.utils.preview.ScreenPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.common_all
import ofcapp.composeapp.generated.resources.common_none
import ofcapp.composeapp.generated.resources.poll_participant_selection_count
import ofcapp.composeapp.generated.resources.poll_participant_selection_desc
import ofcapp.composeapp.generated.resources.poll_start_button
import ofcapp.composeapp.generated.resources.poll_start_loading
import org.jetbrains.compose.resources.stringResource

@Composable
fun PollParticipantSelectionScreen(
    onPollStarted: () -> Unit,
    viewModel: PollViewModel,
) {
    val state = viewModel.state

    LaunchedEffect(state.actionState) {
        when (val actionState = state.actionState) {
            is PollActionState.Success -> {
                if (actionState.action == PollAction.START_POLL) {
                    viewModel.onEvent(PollEvent.ConsumeActionState)
                    onPollStarted()
                }
            }

            is PollActionState.Failure -> {
                if (actionState.action == PollAction.START_POLL) {
                    viewModel.onEvent(PollEvent.ConsumeActionState)
                }
            }

            else -> Unit
        }
    }
    PollParticipantSelectionScreenContent(state, viewModel::onEvent)
}

@Composable
private fun PollParticipantSelectionScreenContent(
    state: PollViewState,
    onEvent: (PollEvent) -> Unit,
) {
    val isStartLoading = state.actionState is PollActionState.Loading && state.actionState.action == PollAction.START_POLL
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(bottom = DimensionsImplementation.spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS, Alignment.Top),
        ) {
            ParticipantList(
                state = state,
                isStartLoading = isStartLoading,
                onEvent = onEvent,
            )
        }
    }
}

@Composable
fun ParticipantList(
    viewModel: PollViewModel,
    isStartLoading: Boolean,
) {
    ParticipantList(viewModel.state, isStartLoading, viewModel::onEvent)
}

@Composable
private fun ParticipantList(
    state: PollViewState,
    isStartLoading: Boolean,
    onEvent: (PollEvent) -> Unit,
) {
    val availableParticipants = remember(state.availableParticipants) { state.availableParticipants.sortedBy { it.lowercase() } }
    val selectedParticipants = state.selectedParticipants
    val selectedParticipantsSet = remember(selectedParticipants) { selectedParticipants.toSet() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding =
        PaddingValues(vertical = DimensionsImplementation.spacing.spacingS)
            .withAdditionalBottomPadding(LocalFloatingBottomBarInset.current),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
    ) {
        item {
            Text(
                text = stringResource(Res.string.poll_participant_selection_desc),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text =
                    stringResource(
                        Res.string.poll_participant_selection_count,
                        state.selectedParticipants.size,
                        state.availableParticipants.size,
                    ),
                    style = AppTextStyles.titleMediumSemiBold(),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                ) {
                    SelectableButton(
                        text = stringResource(Res.string.common_all),
                        isSelected =
                        state.selectedParticipants.size == state.availableParticipants.size &&
                            state.availableParticipants.isNotEmpty(),
                        onSelected = { onEvent(PollEvent.SelectAllParticipants) },
                    )
                    SelectableButton(
                        text = stringResource(Res.string.common_none),
                        isSelected = state.selectedParticipants.isEmpty(),
                        onSelected = { onEvent(PollEvent.ClearParticipantSelection) },
                    )
                }
            }
        }

        items(
            items = availableParticipants,
            key = { it },
            contentType = { "participant_item" },
        ) { playerName ->
            ParticipantItemCard(
                playerName = playerName,
                isSelected = playerName in selectedParticipantsSet,
                onToggle = { onEvent(PollEvent.ToggleParticipantSelection(playerName)) },
            )
        }
        item {
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
        }
        item {
            PrimaryButton(
                text =
                if (isStartLoading) {
                    stringResource(Res.string.poll_start_loading)
                } else {
                    stringResource(Res.string.poll_start_button)
                },
                onClick = { onEvent(PollEvent.StartPollAsHost) },
                enabled = !isStartLoading && state.selectedParticipants.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun ParticipantItemCard(
    playerName: String,
    isSelected: Boolean,
    onToggle: () -> Unit,
) {
    PlayerSelectionCard(
        playerName = playerName,
        isSelected = isSelected,
        onClick = onToggle,
    )
}

@ComponentPreviews
@Composable
private fun ParticipantItemCardSelectedPreview() {
    AppPreview {
        ParticipantItemCard(
            playerName = "Alex",
            isSelected = true,
            onToggle = {},
        )
    }
}

@ComponentPreviews
@Composable
private fun ParticipantItemCardUnselectedPreview() {
    AppPreview {
        ParticipantItemCard(
            playerName = "Sam",
            isSelected = false,
            onToggle = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun PollParticipantSelectionScreenPreview() {
    AppPreview { PollParticipantSelectionScreenContent(previewPollState(), {}) }
}

@ScreenPreviews
@Composable
private fun PollParticipantSelectionEmptyPreview() {
    AppPreview { PollParticipantSelectionScreenContent(previewPollState().copy(selectedParticipants = emptyList()), {}) }
}
