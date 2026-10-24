package com.example.ofcapp.presentation.poll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ofcapp.application.LocalFloatingBottomBarInset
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
import ofcapp.composeapp.generated.resources.common_loading_check_host
import ofcapp.composeapp.generated.resources.common_none
import ofcapp.composeapp.generated.resources.common_retry
import ofcapp.composeapp.generated.resources.poll_host_check_failed
import ofcapp.composeapp.generated.resources.poll_participant_selection_count
import ofcapp.composeapp.generated.resources.poll_participant_selection_desc
import ofcapp.composeapp.generated.resources.poll_selection_active
import ofcapp.composeapp.generated.resources.poll_selection_host_only
import ofcapp.composeapp.generated.resources.poll_start_button
import ofcapp.composeapp.generated.resources.poll_start_loading
import org.jetbrains.compose.resources.stringResource

@Composable
fun PollParticipantSelectionScreen(
    onPollStarted: () -> Unit,
    viewModel: PollViewModel,
) {
    val state = viewModel.state

    LaunchedEffect(viewModel) {
        viewModel.onEvent(PollEvent.ResetEndOption)
        viewModel.onEvent(PollEvent.RefreshHostStatus)
    }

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
    ParticipantList(state = state, isStartLoading = isStartLoading, onEvent = onEvent)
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
    val canEditParticipants = state.canEditParticipants && !isStartLoading

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = DimensionsImplementation.spacing.spacingXS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Text(
                        text = stringResource(Res.string.poll_participant_selection_desc),
                        modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (
                !state.isHostStatusResolved ||
                state.hostStatusError != null ||
                !state.isCurrentUserHost ||
                state.votingStatus.isVotingActive
            ) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Column(modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS)) {
                            when {
                                !state.isHostStatusResolved -> Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text(stringResource(Res.string.common_loading_check_host))
                                }
                                state.hostStatusError != null || !state.isCurrentUserHost -> {
                                    Text(
                                        stringResource(
                                            if (state.hostStatusError != null) {
                                                Res.string.poll_host_check_failed
                                            } else {
                                                Res.string.poll_selection_host_only
                                            },
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    state.hostStatusError?.let {
                                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                    }
                                    TextButton(onClick = { onEvent(PollEvent.RefreshHostStatus) }) {
                                        Text(stringResource(Res.string.common_retry))
                                    }
                                }
                                state.votingStatus.isVotingActive -> Text(
                                    stringResource(Res.string.poll_selection_active),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }

            item {
                VotingEndOptionSelector(
                    selected = state.endOption,
                    enabled = canEditParticipants,
                    onSelected = { onEvent(PollEvent.SelectEndOption(it)) },
                )
            }

            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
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
                    Row(horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS)) {
                        SelectableButton(
                            text = stringResource(Res.string.common_all),
                            isSelected =
                            state.selectedParticipants.size == state.availableParticipants.size &&
                                state.availableParticipants.isNotEmpty(),
                            onSelected = { onEvent(PollEvent.SelectAllParticipants) },
                            enabled = canEditParticipants,
                        )
                        SelectableButton(
                            text = stringResource(Res.string.common_none),
                            isSelected = state.selectedParticipants.isEmpty(),
                            onSelected = { onEvent(PollEvent.ClearParticipantSelection) },
                            enabled = canEditParticipants,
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
                    enabled = canEditParticipants,
                )
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth().padding(bottom = LocalFloatingBottomBarInset.current),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
            shadowElevation = 4.dp,
        ) {
            PrimaryButton(
                text =
                if (isStartLoading) {
                    stringResource(Res.string.poll_start_loading)
                } else {
                    stringResource(Res.string.poll_start_button)
                },
                onClick = { onEvent(PollEvent.StartPollAsHost) },
                enabled = canEditParticipants && state.selectedParticipants.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingXS),
            )
        }
    }
}

@Composable
fun ParticipantItemCard(
    playerName: String,
    isSelected: Boolean,
    onToggle: () -> Unit,
    enabled: Boolean = true,
) {
    PlayerSelectionCard(
        playerName = playerName,
        isSelected = isSelected,
        onClick = onToggle,
        enabled = enabled,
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

@ScreenPreviews
@Composable
private fun PollParticipantHostLoadingPreview() {
    AppPreview { PollParticipantSelectionScreenContent(previewPollState().copy(isHostStatusResolved = false), {}) }
}

@ScreenPreviews
@Composable
private fun PollParticipantHostErrorPreview() {
    AppPreview {
        PollParticipantSelectionScreenContent(
            previewPollState().copy(isCurrentUserHost = false, hostStatusError = "Die Verbindung ist unterbrochen."),
            {},
        )
    }
}
