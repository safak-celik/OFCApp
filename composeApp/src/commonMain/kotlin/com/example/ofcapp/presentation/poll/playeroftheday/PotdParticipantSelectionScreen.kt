package com.example.ofcapp.presentation.poll.playeroftheday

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.components.PlayerSelectionCard
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SelectableButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PotdAction
import com.example.ofcapp.firebase.PotdActionState
import com.example.ofcapp.firebase.PotdEvent
import com.example.ofcapp.firebase.PotdViewModel
import com.example.ofcapp.firebase.PotdViewState
import com.example.ofcapp.presentation.poll.VotingEndOptionSelector
import com.example.ofcapp.presentation.previewPotdState
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ScreenPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.common_all
import ofcapp.composeapp.generated.resources.common_loading_check_host
import ofcapp.composeapp.generated.resources.common_none
import ofcapp.composeapp.generated.resources.potd_participants_desc
import ofcapp.composeapp.generated.resources.potd_participants_selected_count
import ofcapp.composeapp.generated.resources.potd_selection_active
import ofcapp.composeapp.generated.resources.potd_selection_host_only
import ofcapp.composeapp.generated.resources.potd_start_button
import ofcapp.composeapp.generated.resources.potd_start_loading
import org.jetbrains.compose.resources.stringResource

@Composable
fun PotdParticipantSelectionScreen(
    onPotdStarted: () -> Unit,
    viewModel: PotdViewModel,
) {
    val state = viewModel.state

    LaunchedEffect(viewModel) {
        viewModel.onEvent(PotdEvent.ResetEndOption)
    }

    LaunchedEffect(state.actionState) {
        when (val actionState = state.actionState) {
            is PotdActionState.Success -> {
                if (actionState.action == PotdAction.START_POTD) {
                    viewModel.onEvent(PotdEvent.ConsumeActionState)
                    onPotdStarted()
                }
            }

            is PotdActionState.Failure -> {
                if (actionState.action == PotdAction.START_POTD) {
                    viewModel.onEvent(PotdEvent.ConsumeActionState)
                }
            }

            else -> Unit
        }
    }

    PotdParticipantSelectionScreenContent(state, viewModel::onEvent)
}

@Composable
private fun PotdParticipantSelectionScreenContent(
    state: PotdViewState,
    onEvent: (PotdEvent) -> Unit,
) {
    val sortedAvailableParticipants = remember(state.availableParticipants) { state.availableParticipants.sortedBy { it.lowercase() } }
    val isStartLoading = state.actionState is PotdActionState.Loading && state.actionState.action == PotdAction.START_POTD
    val selectedParticipantsSet = remember(state.selectedParticipants) { state.selectedParticipants.toSet() }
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
                        text = stringResource(Res.string.potd_participants_desc),
                        modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!state.isHostStatusResolved || !state.isCurrentUserHost || state.isVotingActive) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        if (!state.isHostStatusResolved) {
                            Row(
                                modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS),
                                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                Text(stringResource(Res.string.common_loading_check_host))
                            }
                        } else {
                            Text(
                                text = stringResource(
                                    if (!state.isCurrentUserHost) {
                                        Res.string.potd_selection_host_only
                                    } else {
                                        Res.string.potd_selection_active
                                    },
                                ),
                                modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }

            item {
                VotingEndOptionSelector(
                    selected = state.endOption,
                    enabled = canEditParticipants,
                    onSelected = { onEvent(PotdEvent.SelectEndOption(it)) },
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
                            Res.string.potd_participants_selected_count,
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
                            onSelected = { onEvent(PotdEvent.SelectAllParticipants) },
                            enabled = canEditParticipants,
                        )
                        SelectableButton(
                            text = stringResource(Res.string.common_none),
                            isSelected = state.selectedParticipants.isEmpty(),
                            onSelected = { onEvent(PotdEvent.ClearParticipantSelection) },
                            enabled = canEditParticipants,
                        )
                    }
                }
            }

            items(
                items = sortedAvailableParticipants,
                key = { it },
                contentType = { "potd_participant_item" },
            ) { playerName ->
                PlayerSelectionCard(
                    playerName = playerName,
                    isSelected = playerName in selectedParticipantsSet,
                    onClick = { onEvent(PotdEvent.ToggleParticipantSelection(playerName)) },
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
                    stringResource(Res.string.potd_start_loading)
                } else {
                    stringResource(Res.string.potd_start_button)
                },
                onClick = { onEvent(PotdEvent.StartPotdAsHost) },
                enabled = canEditParticipants && state.selectedParticipants.size >= 2,
                modifier = Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingXS),
            )
        }
    }
}

@ScreenPreviews
@Composable
private fun PotdParticipantSelectionScreenPreview() {
    AppPreview { PotdParticipantSelectionScreenContent(previewPotdState(), {}) }
}

@ScreenPreviews
@Composable
private fun PotdParticipantSelectionLoadingPreview() {
    AppPreview {
        PotdParticipantSelectionScreenContent(
            previewPotdState().copy(actionState = PotdActionState.Loading(PotdAction.START_POTD)),
            {},
        )
    }
}
