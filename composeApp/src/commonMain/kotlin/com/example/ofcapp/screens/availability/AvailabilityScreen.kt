package com.example.ofcapp.screens.availability

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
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
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import kotlinx.coroutines.delay
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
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
import ofcapp.composeapp.generated.resources.availability_title
import ofcapp.composeapp.generated.resources.availability_voted_no
import ofcapp.composeapp.generated.resources.availability_voted_yes
import ofcapp.composeapp.generated.resources.availability_yes_players
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

private const val HOST_START_EXIT_DURATION_MS = 650L
private val AvailabilityAcceptedColor = Color(0xFF3F8F41)
private val AvailabilityDeclinedColor = Color(0xFFD32F2F)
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
    var renderHostStartCard by remember { mutableStateOf(state.isCurrentUserHost && !state.isAvailabilityActive) }
    var hostStartCardVisible by remember { mutableStateOf(state.isCurrentUserHost && !state.isAvailabilityActive) }
    var showAvailabilityContent by remember { mutableStateOf(state.isAvailabilityActive) }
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

    LaunchedEffect(state.isHostStatusResolved, state.isCurrentUserHost, state.isAvailabilityActive) {
        if (!state.isHostStatusResolved) return@LaunchedEffect

        if (!state.isCurrentUserHost) {
            renderHostStartCard = false
            hostStartCardVisible = false
            showAvailabilityContent = state.isAvailabilityActive
            return@LaunchedEffect
        }

        if (!state.isAvailabilityActive) {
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

    Scaffold(
        containerColor = Color.White,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
                title = { Text(stringResource(Res.string.availability_title)) },
            )
        },
    ) { padding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(DimensionsImplementation.spacing.spacingS),
            shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
            color = Color.White,
            shadowElevation = DimensionsImplementation.spacing.spacing3XS,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(DimensionsImplementation.spacing.spacingS),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(
                    space = DimensionsImplementation.spacing.spacingS,
                    alignment = Alignment.CenterVertically
                )
            ) {
                if (!state.isHostStatusResolved) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                    return@Column
                }

                if (!state.isAvailabilityActive && !state.isCurrentUserHost) {
                    InfoCard(text = stringResource(Res.string.availability_no_active))
                    return@Column
                }

                if (renderHostStartCard) {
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

                if (!showAvailabilityContent) {
                    return@Column
                }
                AnimatedVisibility(
                    visible = !state.hasUserVoted && !hideVoteCard,
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    ActiveAvailabilityCard(
                        scheduledTimeLabel = state.scheduledTimeLabel,
                        currentVote = state.userVote,
                        hasUserVoted = state.hasUserVoted,
                        onSubmitStarted = { hideVoteCard = true },
                        onVoteYes = { viewModel.onEvent(AvailabilityEvent.SubmitYesVote) },
                        onVoteNo = { viewModel.onEvent(AvailabilityEvent.SubmitNoVote) },
                        isVoteLoading =
                            state.actionState is AvailabilityActionState.Loading &&
                                    state.actionState.action == AvailabilityAction.SUBMIT_VOTE,
                    )
                }

                if (state.hasUserVoted) {
                    InfoCard(
                        text = if (state.userVote == true) votedYesMessage else votedNoMessage,
                    )
                }

                ResultCard(
                    yesPlayers = state.yesVoterNames,
                    noPlayers = state.noVoterNames,
                    notVotedPlayers = state.notVotedPlayerNames,
                    time = state.scheduledTimeLabel,
                )

                if (state.isCurrentUserHost) {
                    Spacer(modifier = Modifier.weight(1f))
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

@Composable
private fun HostStartFlowEntryCard(
    isStartLoading: Boolean,
    onStartSetup: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = DimensionsImplementation.spacing.spacingXS),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
        color = Color.White,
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
                color = Color.DarkGray,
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
    val displayScheduledTimeLabel = remember(scheduledTimeLabel) { formatScheduledTimeForActiveCard(scheduledTimeLabel) }

    val isUiLocked = hasUserVoted || isVoteLoading

    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = DimensionsImplementation.spacing.spacingXS),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
        color = Color.White,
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
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = displayScheduledTimeLabel,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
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
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            Modifier
                .height(DimensionsImplementation.spacing.spacingXXL)
                .width(DimensionsImplementation.spacing.spacing4XL)
                .clip(RoundedCornerShape(DimensionsImplementation.spacing.spacingL))
                .background(
                    if (isSelected) {
                        Color(0xFF66BB6A)
                    } else {
                        Color.White
                    },
                )
                .border(
                    width = 1.dp,
                    color = if (isSelected) Color(0xFF66BB6A) else Color.Black,
                    shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingL),
                )
                .clickable { onSelected() },
    ) {
        Text(
            text = text,
            color = if (isSelected) Color.White else Color.Black,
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
    val displayTime = remember(time) { formatScheduledTimeForActiveCard(time) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
        color = Color.White,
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
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (yesPlayers.isNotEmpty()) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
                ) {
                    Text(
                        text = stringResource(Res.string.availability_yes_players),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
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
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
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
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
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
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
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
        color = Color.White,
        shadowElevation = DimensionsImplementation.spacing.spacing3XS,
    ) {
        Text(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(DimensionsImplementation.spacing.spacingS),
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.DarkGray,
            textAlign = TextAlign.Center,
        )
    }
}

private fun formatScheduledTimeForActiveCard(label: String): String {
    val trimmed = label.trim()
    if (trimmed.isEmpty()) return trimmed

    val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    val todayString = "${today.day.toString().padStart(2, '0')}.${today.month.number.toString().padStart(2, '0')}.${today.year}"

    val dateTimePattern = Regex("^(\\d{2}\\.\\d{2}\\.\\d{4})\\s+(\\d{2}:\\d{2})(?:\\s*Uhr)?$", RegexOption.IGNORE_CASE)
    val todayPattern = Regex("^Heute(?:\\s+um)?\\s+(\\d{2}:\\d{2})(?:\\s*Uhr)?$", RegexOption.IGNORE_CASE)

    val dateTimeMatch = dateTimePattern.matchEntire(trimmed)
    if (dateTimeMatch != null) {
        val (datePart, timePart) = dateTimeMatch.destructured
        if (datePart == todayString) {
            return "Heute um $timePart Uhr"
        }
        return "$datePart $timePart Uhr"
    }

    val todayMatch = todayPattern.matchEntire(trimmed)
    if (todayMatch != null) {
        val timePart = todayMatch.groupValues[1]
        return "Heute um $timePart Uhr"
    }

    return trimmed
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
