package com.example.clubsrating.feature.poll.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import clubsrating.composeapp.generated.resources.common_retry
import clubsrating.composeapp.generated.resources.participant_not_registered_poll_hint
import clubsrating.composeapp.generated.resources.participant_registered_hint
import clubsrating.composeapp.generated.resources.poll_host_check_failed
import clubsrating.composeapp.generated.resources.poll_participant_selection_count
import clubsrating.composeapp.generated.resources.poll_participant_selection_desc
import clubsrating.composeapp.generated.resources.poll_selection_active
import clubsrating.composeapp.generated.resources.poll_selection_host_only
import clubsrating.composeapp.generated.resources.poll_start_button
import clubsrating.composeapp.generated.resources.poll_start_loading
import clubsrating.composeapp.generated.resources.poll_title
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.application.LocalFloatingBottomBarInset
import com.example.clubsrating.components.AppGlassSurface
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.PlayerSelectionCard
import com.example.clubsrating.components.RegistrationLegend
import com.example.clubsrating.components.buttons.FilterButton
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.components.error.LocalAppErrorSheet
import com.example.clubsrating.components.error.ReportScreenError
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.components.tour.LocalTourTargets
import com.example.clubsrating.components.tour.TourTarget
import com.example.clubsrating.components.tour.tourTarget
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.dimensions.VerticalSpacerS
import com.example.clubsrating.dimensions.VerticalSpacerXS
import com.example.clubsrating.feature.poll.domain.policy.ParticipantRegistrationPolicy
import com.example.clubsrating.presentation.previewPollState
import com.example.clubsrating.utils.AppTextStyles
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

@Composable
fun PollParticipantSelectionScreen(
    onPollStarted: () -> Unit,
    viewModel: PollViewModel,
) {
    TrackScreenView(AnalyticsScreen.POLL_PARTICIPANTS)
    val state = viewModel.state

    LaunchedEffect(viewModel) {
        viewModel.onEvent(PollEvent.ResetEndOption)
        viewModel.onEvent(PollEvent.RefreshHostStatus)
        viewModel.onEvent(PollEvent.RefreshRegisteredPlayers)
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
    val errorSheet = LocalAppErrorSheet.current
    ReportScreenError(
        key = "poll_host_status",
        error = state.hostStatusFailure?.let { ScreenError(it) },
        isLoading = !state.isHostStatusResolved,
        onRetry = { viewModel.onEvent(PollEvent.RefreshHostStatus) },
    )
    PollParticipantSelectionScreenContent(state) { event ->
        if (event is PollEvent.RefreshHostStatus) errorSheet.onUserRetry("poll_host_status")
        viewModel.onEvent(event)
    }
}

@Composable
internal fun PollParticipantSelectionScreenContent(
    state: PollViewState,
    onEvent: (PollEvent) -> Unit,
) {
    val isStartLoading = state.actionState is PollActionState.Loading && state.actionState.action == PollAction.START_POLL
    ParticipantList(state = state, isStartLoading = isStartLoading, onEvent = onEvent)
}

@Composable
private fun ParticipantList(
    state: PollViewState,
    isStartLoading: Boolean,
    onEvent: (PollEvent) -> Unit,
) {
    val showsRegistrationStatus = state.showsRegistrationStatus
    val availableParticipants = remember(state.availableParticipants, state.registeredPlayers, showsRegistrationStatus) {
        ParticipantRegistrationPolicy.sorted(state.availableParticipants, if (showsRegistrationStatus) state.registeredPlayers else emptyList())
    }
    val selectedParticipants = state.selectedParticipants
    val selectedParticipantsSet = remember(selectedParticipants) { selectedParticipants.toSet() }
    val canEditParticipants = state.canEditParticipants && !isStartLoading

    val listState = rememberLazyListState()
    val tourTarget = LocalTourTargets.current?.active
    val showsHostStatus = !state.isHostStatusResolved ||
        state.hostStatusFailure != null ||
        !state.isCurrentUserHost ||
        state.votingStatus.isVotingActive
    // Description and end option come first, followed by two optional items.
    val countRowIndex = 2 + (if (showsHostStatus) 1 else 0) + (if (showsRegistrationStatus) 1 else 0)
    // Items outside the viewport are not composed, so the list has to scroll before the tour can point at them.
    LaunchedEffect(tourTarget) {
        when (tourTarget) {
            // To the top, so the first players fit into the highlight as well.
            TourTarget.POLL_PARTICIPANTS -> listState.animateScrollToItem(countRowIndex)
            TourTarget.POLL_START_BUTTON -> listState.animateScrollToItem((listState.layoutInfo.totalItemsCount - 1).coerceAtLeast(0))
            else -> Unit
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                top = DimensionsImplementation.spacing.spacingS,
                bottom = LocalFloatingBottomBarInset.current,
            ),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            item(key = "participant_selection_description") {
                Text(
                    text = stringResource(Res.string.poll_participant_selection_desc),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                VerticalSpacerXS()
            }
            if (showsHostStatus) {
                item(key = "host_status") {
                    AppGlassSurface(
                        shape = MaterialTheme.shapes.medium,
                        legacyContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        legacyBorder = null,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ) {
                        Column(modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS)) {
                            when {
                                !state.isHostStatusResolved -> Row(
                                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text(stringResource(Res.string.common_loading_check_host))
                                }

                                state.hostStatusFailure != null || !state.isCurrentUserHost -> {
                                    AppStateHeader(
                                        title = stringResource(Res.string.poll_title),
                                        description = stringResource(
                                            if (state.hostStatusFailure != null) {
                                                Res.string.poll_host_check_failed
                                            } else {
                                                Res.string.poll_selection_host_only
                                            },
                                        ),
                                        icon = Icons.Rounded.Lock,
                                        compact = true,
                                    )
                                    TextButton(onClick = { onEvent(PollEvent.RefreshHostStatus) }, modifier = Modifier.focusRing(CircleShape)) {
                                        Text(stringResource(Res.string.common_retry))
                                    }
                                }

                                state.votingStatus.isVotingActive -> AppStateHeader(
                                    title = stringResource(Res.string.poll_title),
                                    description = stringResource(Res.string.poll_selection_active),
                                    icon = Icons.Rounded.HowToVote,
                                    compact = true,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "voting_end_option") {
                VotingEndOptionSelector(
                    selected = state.endOption,
                    enabled = canEditParticipants,
                    onSelected = { onEvent(PollEvent.SelectEndOption(it)) },
                )
            }

            if (showsRegistrationStatus) {
                item(key = "registration_legend") {
                    RegistrationLegend(
                        registeredHint = stringResource(Res.string.participant_registered_hint),
                        notRegisteredHint = stringResource(Res.string.participant_not_registered_poll_hint),
                    )
                }
            }

            item(key = "participant_count_filter") {
                FlowRow(
                    modifier = Modifier.fillMaxWidth().tourTarget(TourTarget.POLL_PARTICIPANTS),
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
                            onEvent(if (it) PollEvent.SelectAllParticipants else PollEvent.ClearParticipantSelection)
                        },
                        modifier = Modifier,
                        enabled = canEditParticipants,
                    )
                }
            }

            items(
                items = availableParticipants,
                key = { "participant:$it" },
                contentType = { "participant_item" },
            ) { playerName ->
                val position = availableParticipants.indexOf(playerName)
                // The tour highlights the count together with the first few players.
                val tourModifier = if (position < TOUR_HIGHLIGHTED_PLAYERS) {
                    Modifier.tourTarget(TourTarget.POLL_PARTICIPANTS, part = position + 1)
                } else {
                    Modifier
                }
                Box(tourModifier) {
                    ParticipantItemCard(
                        playerName = playerName,
                        isSelected = playerName in selectedParticipantsSet,
                        onToggle = { onEvent(PollEvent.ToggleParticipantSelection(playerName)) },
                        enabled = canEditParticipants,
                        isRegistered = if (showsRegistrationStatus) {
                            ParticipantRegistrationPolicy.isRegistered(playerName, state.registeredPlayers)
                        } else {
                            null
                        },
                    )
                }
            }

            item(key = "start_poll_button") {
                VerticalSpacerS()
                PrimaryButton(
                    text =
                    if (isStartLoading) {
                        stringResource(Res.string.poll_start_loading)
                    } else {
                        stringResource(Res.string.poll_start_button)
                    },
                    modifier = Modifier.tourTarget(TourTarget.POLL_START_BUTTON),
                    onClick = { onEvent(PollEvent.StartPollAsHost) },
                    enabled = canEditParticipants && state.selectedParticipants.isNotEmpty(),
                )
            }
        }
    }
}

private const val TOUR_HIGHLIGHTED_PLAYERS = 3

@Composable
fun ParticipantItemCard(
    playerName: String,
    isSelected: Boolean,
    onToggle: () -> Unit,
    enabled: Boolean = true,
    isRegistered: Boolean? = null,
) {
    PlayerSelectionCard(
        playerName = playerName,
        isSelected = isSelected,
        onClick = onToggle,
        enabled = enabled,
        isRegistered = isRegistered,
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
            previewPollState().copy(isCurrentUserHost = false, hostStatusFailure = AppError.NO_INTERNET),
            {},
        )
    }
}
