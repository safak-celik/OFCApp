package com.example.ofcapp.screens.availability.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.screens.availability.AvailabilityAction
import com.example.ofcapp.screens.availability.AvailabilityActionState
import com.example.ofcapp.screens.availability.AvailabilityEvent
import com.example.ofcapp.screens.availability.AvailabilityViewModel
import com.example.ofcapp.screens.availability.components.ActiveAvailabilityCard
import com.example.ofcapp.screens.availability.components.HostStartFlowEntryCard
import com.example.ofcapp.screens.availability.components.InfoCard
import com.example.ofcapp.screens.availability.components.ResultCard
import kotlinx.coroutines.delay
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.availability_end_as_host
import ofcapp.composeapp.generated.resources.availability_no_active
import ofcapp.composeapp.generated.resources.availability_voted_no
import ofcapp.composeapp.generated.resources.availability_voted_yes
import org.jetbrains.compose.resources.stringResource

private const val HOST_START_EXIT_DURATION_MS = 650L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvailabilityScreen(
    viewModel: AvailabilityViewModel,
    onNavigateToStartSetup: () -> Unit = {},
) {
    TrackScreenView(AnalyticsScreen.AVAILABILITY)

    val state = viewModel.state
    var hideVoteCard by remember(state.currentRoundId) { mutableStateOf(false) }
    var renderHostStartCard by remember { mutableStateOf(state.isCurrentUserHost && !state.votingStatus.isAvailabilityActive) }
    var hostStartCardVisible by remember { mutableStateOf(state.isCurrentUserHost && !state.votingStatus.isAvailabilityActive) }
    var showAvailabilityContent by remember { mutableStateOf(state.votingStatus.isAvailabilityActive) }
    val votedYesMessage = stringResource(Res.string.availability_voted_yes)
    val votedNoMessage = stringResource(Res.string.availability_voted_no)

    LaunchedEffect(state.actionState) {
        when (val action = state.actionState) {
            is AvailabilityActionState.Failure -> {
                viewModel.onEvent(AvailabilityEvent.ConsumeActionState)
            }

            is AvailabilityActionState.Success -> {
                when (action.action) {
                    AvailabilityAction.OBSERVE_AVAILABILITY -> Unit
                    else -> viewModel.onEvent(AvailabilityEvent.ConsumeActionState)
                }
            }

            else -> Unit
        }
    }

    LaunchedEffect(state.isHostStatusResolved, state.isCurrentUserHost, state.votingStatus.isAvailabilityActive) {
        if (!state.isHostStatusResolved) return@LaunchedEffect

        if (!state.isCurrentUserHost) {
            renderHostStartCard = false
            hostStartCardVisible = false
            showAvailabilityContent = state.votingStatus.isAvailabilityActive
            return@LaunchedEffect
        }

        if (!state.votingStatus.isAvailabilityActive) {
            showAvailabilityContent = false
            renderHostStartCard = true
            hostStartCardVisible = true
            return@LaunchedEffect
        }

        if (renderHostStartCard || hostStartCardVisible) {
            hostStartCardVisible = false
            delay(HOST_START_EXIT_DURATION_MS)
            renderHostStartCard = false
        }

        showAvailabilityContent = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            !state.isHostStatusResolved -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            !state.votingStatus.isAvailabilityActive && !state.isCurrentUserHost -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    InfoCard(text = stringResource(Res.string.availability_no_active))
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = DimensionsImplementation.spacing.spacingS),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
                ) {
                    if (renderHostStartCard) {
                        item {
                            AnimatedVisibility(
                                visible = hostStartCardVisible,
                                exit =
                                slideOutVertically(
                                    targetOffsetY = { -it },
                                    animationSpec = tween(durationMillis = 650),
                                ) +
                                    fadeOut(animationSpec = tween(durationMillis = 650)) +
                                    shrinkVertically(animationSpec = tween(durationMillis = 650)),
                            ) {
                                HostStartFlowEntryCard(
                                    isStartLoading =
                                    state.actionState is AvailabilityActionState.Loading &&
                                        state.actionState.action == AvailabilityAction.START_AVAILABILITY,
                                    onStartSetup = onNavigateToStartSetup,
                                )
                            }
                        }
                    }

                    if (showAvailabilityContent) {
                        item {
                            AnimatedVisibility(
                                visible = !state.votingStatus.hasUserVoted && !hideVoteCard,
                                exit = fadeOut() + shrinkVertically(),
                            ) {
                                ActiveAvailabilityCard(
                                    scheduledTimeLabel = state.timeSelection.scheduledTimeLabel,
                                    currentVote = state.votingStatus.userVote,
                                    hasUserVoted = state.votingStatus.hasUserVoted,
                                    onSubmitStarted = { hideVoteCard = true },
                                    onVoteYes = { viewModel.onEvent(AvailabilityEvent.SubmitYesVote) },
                                    onVoteNo = { viewModel.onEvent(AvailabilityEvent.SubmitNoVote) },
                                    isVoteLoading =
                                    state.actionState is AvailabilityActionState.Loading &&
                                        state.actionState.action == AvailabilityAction.SUBMIT_VOTE,
                                )
                            }
                        }

                        if (state.votingStatus.hasUserVoted) {
                            item {
                                InfoCard(
                                    text = if (state.votingStatus.userVote == true) votedYesMessage else votedNoMessage,
                                )
                            }
                        }

                        item {
                            ResultCard(
                                yesPlayers = state.votingStatus.yesVoterNames,
                                noPlayers = state.votingStatus.noVoterNames,
                                notVotedPlayers = state.notVotedPlayerNames,
                                time = state.timeSelection.scheduledTimeLabel,
                            )
                        }

                        if (state.isCurrentUserHost) {
                            item {
                                SecondaryButton(
                                    modifier = Modifier.fillMaxWidth(),
                                    text = stringResource(Res.string.availability_end_as_host),
                                    onClick = { viewModel.onEvent(AvailabilityEvent.EndAvailabilityAsHost) },
                                    enabled = state.actionState !is AvailabilityActionState.Loading,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
