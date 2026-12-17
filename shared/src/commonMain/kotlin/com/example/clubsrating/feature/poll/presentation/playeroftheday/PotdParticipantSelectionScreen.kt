package com.example.clubsrating.feature.poll.presentation.playeroftheday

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.common_all
import clubsrating.composeapp.generated.resources.common_loading_check_host
import clubsrating.composeapp.generated.resources.common_none
import clubsrating.composeapp.generated.resources.participant_not_registered_potd_hint
import clubsrating.composeapp.generated.resources.participant_registered_hint
import clubsrating.composeapp.generated.resources.potd_participants_desc
import clubsrating.composeapp.generated.resources.potd_participants_selected_count
import clubsrating.composeapp.generated.resources.potd_selection_active
import clubsrating.composeapp.generated.resources.potd_selection_host_only
import clubsrating.composeapp.generated.resources.potd_start_button
import clubsrating.composeapp.generated.resources.potd_start_loading
import clubsrating.composeapp.generated.resources.potd_title
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.application.LocalFloatingBottomBarInset
import com.example.clubsrating.components.AppGlassSurface
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.PlayerSelectionCard
import com.example.clubsrating.components.RegistrationLegend
import com.example.clubsrating.components.buttons.FilterButton
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.dimensions.VerticalSpacerS
import com.example.clubsrating.feature.poll.domain.policy.ParticipantRegistrationPolicy
import com.example.clubsrating.feature.poll.presentation.VotingEndOptionSelector
import com.example.clubsrating.presentation.previewPotdState
import com.example.clubsrating.utils.AppTextStyles
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

@Composable
fun PotdParticipantSelectionScreen(
    onPotdStarted: () -> Unit,
    viewModel: PotdViewModel,
) {
    TrackScreenView(AnalyticsScreen.POTD_PARTICIPANTS)
    val state = viewModel.state

    LaunchedEffect(viewModel) {
        viewModel.onEvent(PotdEvent.ResetEndOption)
        viewModel.onEvent(PotdEvent.RefreshRegisteredPlayers)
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
internal fun PotdParticipantSelectionScreenContent(
    state: PotdViewState,
    onEvent: (PotdEvent) -> Unit,
) {
    val showsRegistrationStatus = state.showsRegistrationStatus
    val sortedAvailableParticipants = remember(state.availableParticipants, state.registeredPlayers, showsRegistrationStatus) {
        ParticipantRegistrationPolicy.sorted(state.availableParticipants, if (showsRegistrationStatus) state.registeredPlayers else emptyList())
    }
    val isStartLoading = state.actionState is PotdActionState.Loading && state.actionState.action == PotdAction.START_POTD
    val selectedParticipantsSet = remember(state.selectedParticipants) { state.selectedParticipants.toSet() }
    val canEditParticipants = state.canEditParticipants && !isStartLoading

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                top = DimensionsImplementation.spacing.spacingS,
                bottom = LocalFloatingBottomBarInset.current,
            ),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            item {
                Text(
                    text = stringResource(Res.string.potd_participants_desc),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!state.isHostStatusResolved || !state.isCurrentUserHost || state.isVotingActive) {
                item {
                    AppGlassSurface(
                        shape = MaterialTheme.shapes.medium,
                        legacyContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        legacyBorder = null,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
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
                            AppStateHeader(
                                title = stringResource(Res.string.potd_title),
                                description = stringResource(
                                    if (!state.isCurrentUserHost) {
                                        Res.string.potd_selection_host_only
                                    } else {
                                        Res.string.potd_selection_active
                                    },
                                ),
                                modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS),
                                icon = if (!state.isCurrentUserHost) Icons.Rounded.Lock else Icons.Rounded.EmojiEvents,
                                compact = true,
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

            if (showsRegistrationStatus) {
                item {
                    RegistrationLegend(
                        registeredHint = stringResource(Res.string.participant_registered_hint),
                        notRegisteredHint = stringResource(Res.string.participant_not_registered_potd_hint),
                    )
                }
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
                    FilterButton(
                        options = listOf(true, false),
                        selected = when {
                            state.availableParticipants.isNotEmpty() &&
                                state.selectedParticipants.size == state.availableParticipants.size -> true

                            state.selectedParticipants.isEmpty() -> false
                            else -> null
                        },
                        label = { if (it) stringResource(Res.string.common_all) else stringResource(Res.string.common_none) },
                        onSelected = {
                            onEvent(if (it) PotdEvent.SelectAllParticipants else PotdEvent.ClearParticipantSelection)
                        },
                        modifier = Modifier,
                        enabled = canEditParticipants,
                    )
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
                    isRegistered = if (showsRegistrationStatus) {
                        ParticipantRegistrationPolicy.isRegistered(playerName, state.registeredPlayers)
                    } else {
                        null
                    },
                )
            }
            item {
                VerticalSpacerS()
                PrimaryButton(
                    text =
                    if (isStartLoading) {
                        stringResource(Res.string.potd_start_loading)
                    } else {
                        stringResource(Res.string.potd_start_button)
                    },
                    onClick = { onEvent(PotdEvent.StartPotdAsHost) },
                    enabled = canEditParticipants && state.selectedParticipants.size >= 2,
                )
            }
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
