package com.example.ofcapp.screens.availability

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.application.withAdditionalBottomPadding
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.screens.availability.components.ActiveAvailabilityCard
import com.example.ofcapp.screens.availability.components.HostStartFlowEntryCard
import com.example.ofcapp.screens.availability.components.ResultCard
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import kotlinx.coroutines.delay
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.availability_end_as_host
import ofcapp.composeapp.generated.resources.availability_no_active
import ofcapp.composeapp.generated.resources.availability_no_active_desc
import ofcapp.composeapp.generated.resources.availability_results
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Duration.Companion.milliseconds

private const val HOST_START_EXIT_DURATION_MS = 650L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvailabilityScreen(
    viewModel: AvailabilityViewModel,
    onNavigateToStartSetup: () -> Unit = {},
    onNavigateToTeamCalendar: () -> Unit = {},
) {
    TrackScreenView(AnalyticsScreen.AVAILABILITY)

    val state = viewModel.state
    var hideVoteCard by remember(state.currentRoundId) { mutableStateOf(false) }
    var renderHostStartCard by remember { mutableStateOf(state.isCurrentUserHost && !state.votingStatus.isAvailabilityActive) }
    var hostStartCardVisible by remember { mutableStateOf(state.isCurrentUserHost && !state.votingStatus.isAvailabilityActive) }
    var showAvailabilityContent by remember { mutableStateOf(state.votingStatus.isAvailabilityActive) }
    val displayTime = remember(state.timeSelection.scheduledTimeLabel) { formatScheduledTimeForDisplay(state.timeSelection.scheduledTimeLabel) }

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
            delay(HOST_START_EXIT_DURATION_MS.milliseconds)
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
                NoAvailabilityScreenComponent(onNavigateToTeamCalendar = onNavigateToTeamCalendar)
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = DimensionsImplementation.spacing.spacingS)
                        .withAdditionalBottomPadding(LocalFloatingBottomBarInset.current),
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
                ) {
                    item {
                        SecondaryButton(
                            modifier = Modifier.fillMaxWidth(),
                            text = "Team Kalender",
                            onClick = onNavigateToTeamCalendar,
                            enabled = true,
                        )
                    }

                    if (renderHostStartCard) {
                        item {
                            Column(modifier = Modifier.fillMaxSize()) {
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
                            Text(
                                modifier = Modifier.fillMaxWidth(),
                                text = stringResource(Res.string.availability_results, displayTime),
                                style = AppTextStyles.titleLargeBold(),
                                textAlign = TextAlign.Center,
                            )
                        }

                        item {
                            AnimatedVisibility(
                                visible = !state.votingStatus.hasUserVoted && !hideVoteCard,
                                exit = fadeOut() + shrinkVertically(),
                            ) {
                                ActiveAvailabilityCard(
                                    scheduledTimeLabel = state.timeSelection.scheduledTimeLabel,
                                    notificationBody = state.notificationBody,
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

                        item {
                            ResultCard(
                                yesPlayers = state.votingStatus.yesVoterNames,
                                noPlayers = state.votingStatus.noVoterNames,
                                notVotedPlayers = state.notVotedPlayerNames,
                            )
                        }
                        item {
                            if (state.isCurrentUserHost) {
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

@Composable
fun NoAvailabilityScreenComponent(onNavigateToTeamCalendar: () -> Unit = {}) {
    Column(
        modifier = Modifier.fillMaxSize().padding(bottom = LocalFloatingBottomBarInset.current),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            modifier = Modifier.size(width = 200.dp, height = 200.dp),
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = AppColors.AccentBlue,
        )
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

        Text(
            text = stringResource(Res.string.availability_no_active),
            style = AppTextStyles.titleMediumSemiBold(),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
        Text(
            text = stringResource(Res.string.availability_no_active_desc),
            style = AppTextStyles.bodyMedium(),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingM))
        SecondaryButton(
            modifier = Modifier.fillMaxWidth(),
            text = "Team Kalender",
            onClick = onNavigateToTeamCalendar,
            enabled = true,
        )
        Spacer(modifier = Modifier.weight(1f))
    }
}

@Composable
@Preview
fun EmptySummaryScreenComponentPreview() {
    Surface {
        NoAvailabilityScreenComponent()
    }
}
