package com.example.ofcapp.screens.availability

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.AppSnackbarHost
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import kotlinx.coroutines.delay
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.availability_end_as_host
import ofcapp.composeapp.generated.resources.availability_host_hint
import ofcapp.composeapp.generated.resources.availability_join
import ofcapp.composeapp.generated.resources.availability_no_active
import ofcapp.composeapp.generated.resources.availability_no_pending_votes
import ofcapp.composeapp.generated.resources.availability_no_players
import ofcapp.composeapp.generated.resources.availability_pending_players
import ofcapp.composeapp.generated.resources.availability_results
import ofcapp.composeapp.generated.resources.availability_submit_no
import ofcapp.composeapp.generated.resources.availability_submit_vote
import ofcapp.composeapp.generated.resources.availability_submit_yes
import ofcapp.composeapp.generated.resources.availability_voted_no
import ofcapp.composeapp.generated.resources.availability_voted_yes
import ofcapp.composeapp.generated.resources.availability_yes_players
import org.jetbrains.compose.resources.stringResource

private const val HOST_START_EXIT_DURATION_MS = 650L
private val AvailabilityAcceptedColor = AppColors.PrimaryGreenDark
private val AvailabilityDeclinedColor = AppColors.ErrorRedDark
private val AvailabilityPendingColor = Color.Gray.copy(alpha = 0.7f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvailabilityScreen(
    viewModel: AvailabilityViewModel,
    onNavigateToStartSetup: () -> Unit = {},
) {
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }
    var hideVoteCard by remember(state.currentRoundId) { mutableStateOf(false) }
    var renderHostStartCard by remember { mutableStateOf(state.isCurrentUserHost && !state.votingStatus.isAvailabilityActive) }
    var hostStartCardVisible by remember { mutableStateOf(state.isCurrentUserHost && !state.votingStatus.isAvailabilityActive) }
    var showAvailabilityContent by remember { mutableStateOf(state.votingStatus.isAvailabilityActive) }
    val votedYesMessage = stringResource(Res.string.availability_voted_yes)
    val votedNoMessage = stringResource(Res.string.availability_voted_no)

    LaunchedEffect(state.actionState) {
        when (val action = state.actionState) {
            is AvailabilityActionState.Failure -> {
                snackbarHostState.showSnackbar(action.message)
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

        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun HostStartFlowEntryCard(
    isStartLoading: Boolean,
    onStartSetup: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = DimensionsImplementation.spacing.spacingXS),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = DimensionsImplementation.spacing.spacing3XS,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
        ) {
            Text(
                text = stringResource(Res.string.availability_host_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            PrimaryButton(
                modifier = Modifier.fillMaxWidth(),
                text = "Umfrage vorbereiten",
                onClick = onStartSetup,
                enabled = !isStartLoading,
            )
        }
    }
}

@Composable
private fun ActiveAvailabilityCard(
    scheduledTimeLabel: String,
    currentVote: Boolean?,
    hasUserVoted: Boolean,
    onSubmitStarted: () -> Unit,
    onVoteYes: () -> Unit,
    onVoteNo: () -> Unit,
    isVoteLoading: Boolean,
) {
    var selectedVote by remember(currentVote) { mutableStateOf(currentVote) }
    val displayScheduledTimeLabel = remember(scheduledTimeLabel) { formatScheduledTimeForDisplay(scheduledTimeLabel) }

    val isUiLocked = hasUserVoted || isVoteLoading

    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = DimensionsImplementation.spacing.spacingXS),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = DimensionsImplementation.spacing.spacing3XS,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DimensionsImplementation.spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
        ) {
            Text(
                text = stringResource(Res.string.availability_join),
                style = AppTextStyles.titleMediumBold(),
            )
            Text(
                text = displayScheduledTimeLabel,
                style = AppTextStyles.bodyMediumSemiBold(),
            )
            Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                ButtonSelection(
                    text = stringResource(Res.string.availability_submit_yes),
                    isSelected = selectedVote == true,
                    onSelected = {
                        if (!isUiLocked) selectedVote = true
                    },
                )
                ButtonSelection(
                    text = stringResource(Res.string.availability_submit_no),
                    isSelected = selectedVote == false,
                    onSelected = {
                        if (!isUiLocked) selectedVote = false
                    },
                )
            }
            Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
            PrimaryButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.availability_submit_vote),
                onClick = {
                    if (isUiLocked) return@PrimaryButton
                    val vote = selectedVote ?: return@PrimaryButton
                    onSubmitStarted()
                    if (vote) onVoteYes() else onVoteNo()
                },
                enabled = !isUiLocked && selectedVote != null,
            )
        }
    }
}

@Composable
private fun ButtonSelection(
    text: String,
    isSelected: Boolean,
    onSelected: () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val selectedColor = if (isDark) AppColors.PrimaryGreenDeep else AppColors.PrimaryGreen
    val unselectedBgColor = if (isDark) AppColors.NeutralCharcoal else Color.White
    val unselectedBorderColor = if (isDark) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface

    Box(
        contentAlignment = Alignment.Center,
        modifier =
        Modifier
            .height(DimensionsImplementation.spacing.spacingXXL)
            .width(DimensionsImplementation.spacing.spacing4XL)
            .clip(RoundedCornerShape(DimensionsImplementation.spacing.spacingL))
            .background(if (isSelected) selectedColor else unselectedBgColor)
            .border(
                width = 1.dp,
                color = if (isSelected) selectedColor else unselectedBorderColor,
                shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingL),
            )
            .clickable { onSelected() },
    ) {
        Text(
            text = text,
            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
        )
    }
}

@Composable
private fun ResultCard(
    yesPlayers: List<String>,
    noPlayers: List<String>,
    notVotedPlayers: List<String>,
    time: String,
) {
    val displayTime = remember(time) { formatScheduledTimeForDisplay(time) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = DimensionsImplementation.spacing.spacing3XS,
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(DimensionsImplementation.spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            Text(
                text = stringResource(Res.string.availability_results, displayTime),
                style = AppTextStyles.titleMediumBold(),
            )
            if (yesPlayers.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
                ) {
                    Text(
                        text = stringResource(Res.string.availability_yes_players),
                        style = AppTextStyles.titleSmallSemiBold(),
                    )
                    Text(
                        text = "(${yesPlayers.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = AvailabilityAcceptedColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                PlayerNameList(
                    playerNames = yesPlayers,
                    textColor = AvailabilityAcceptedColor,
                )
            }
            if (noPlayers.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
                ) {
                    Text(
                        text = stringResource(Res.string.availability_no_players),
                        style = AppTextStyles.titleSmallSemiBold(),
                    )
                    Text(
                        text = "(${noPlayers.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = AvailabilityDeclinedColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                PlayerNameList(
                    playerNames = noPlayers,
                    textColor = AvailabilityDeclinedColor,
                )
            }
            Text(
                text = stringResource(Res.string.availability_pending_players),
                style = AppTextStyles.titleSmallSemiBold(),
                color = AvailabilityPendingColor,
            )
            if (notVotedPlayers.isEmpty()) {
                Text(
                    text = stringResource(Res.string.availability_no_pending_votes),
                    style = MaterialTheme.typography.bodySmall,
                    color = AvailabilityPendingColor,
                )
            } else {
                PlayerNameList(
                    playerNames = notVotedPlayers,
                    textColor = AvailabilityPendingColor,
                )
            }
        }
    }
}

@Composable
private fun PlayerNameList(
    playerNames: List<String>,
    textColor: Color,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
    ) {
        playerNames.forEach { playerName ->
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = playerName,
                style = AppTextStyles.bodyMediumSemiBold(),
                color = textColor,
                textAlign = TextAlign.Start,
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Preview
@Composable
private fun ButtonSelectionPreview() {
    Box(modifier = Modifier.padding(16.dp).background(Color.White)) {
        ButtonSelection(
            text = "ja",
            isSelected = false,
            onSelected = {},
        )
    }
}

@Preview
@Composable
private fun ActiveAvailabilityCardPreView() {
    ActiveAvailabilityCard(
        scheduledTimeLabel = "Heute 20:00 Uhr",
        currentVote = null,
        hasUserVoted = false,
        onSubmitStarted = {},
        onVoteYes = {},
        onVoteNo = {},
        isVoteLoading = false,
    )
}

@Composable
private fun InfoCard(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = DimensionsImplementation.spacing.spacingXS),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = DimensionsImplementation.spacing.spacing3XS,
    ) {
        Text(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(DimensionsImplementation.spacing.spacingS),
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}


@Preview
@Composable
private fun ResultCardPreview() {
    ResultCard(
        yesPlayers = listOf("Spieler1", "Spieler 2", "Spieler3"),
        noPlayers = listOf("Spieler6", "Spieler7"),
        notVotedPlayers = listOf("Spieler4", "Spieler5"),
        time = "18 Uhr",
    )
}

@Preview
@Composable
private fun InfoCardPreview() {
    InfoCard("Hallo")
}
