package com.example.ofcapp.screens.availability

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerLayoutType
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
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
import ofcapp.composeapp.generated.resources.availability_schedule_for_today
import ofcapp.composeapp.generated.resources.availability_start
import ofcapp.composeapp.generated.resources.availability_submit_no
import ofcapp.composeapp.generated.resources.availability_submit_vote
import ofcapp.composeapp.generated.resources.availability_submit_yes
import ofcapp.composeapp.generated.resources.availability_title
import ofcapp.composeapp.generated.resources.availability_voted_no
import ofcapp.composeapp.generated.resources.availability_voted_yes
import ofcapp.composeapp.generated.resources.availability_yes_players
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Instant

private const val HOST_START_EXIT_DURATION_MS = 650L
private val AvailabilityAcceptedColor = Color(0xFF3F8F41)
private val AvailabilityDeclinedColor = Color(0xFFD32F2F)
private val AvailabilityPendingColor = Color.Gray.copy(alpha = 0.7f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvailabilityScreen(viewModel: AvailabilityViewModel) {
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
        Column(
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = DimensionsImplementation.spacing.spacingM),
        ) {
            if (!state.isHostStatusResolved) {
                Spacer(Modifier.height(DimensionsImplementation.spacing.spacingL))
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
                return@Column
            }

            if (!state.isAvailabilityActive && !state.isCurrentUserHost) {
                Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
                InfoCard(text = stringResource(Res.string.availability_no_active))
                return@Column
            }

            if (renderHostStartCard) {
                AnimatedVisibility(
                    visible = hostStartCardVisible,
                    exit =
                        slideOutVertically(
                            targetOffsetY = { -it },
                            animationSpec = tween(durationMillis = 650)
                        ) +
                                fadeOut(
                                    animationSpec = tween(durationMillis = 650)
                                ) +
                                shrinkVertically(
                                    animationSpec = tween(durationMillis = 650)
                                )
                ) {
                    HostStartComponent(
                        initialDateMillis = state.selectedDateMillis,
                        initialHour = state.selectedHour,
                        initialMinute = state.selectedMinute,
                        onDateChanged = { utcDateMillis ->
                            viewModel.onEvent(AvailabilityEvent.SetDate(utcDateMillis))
                        },
                        onTimeChanged = { h, m ->
                            viewModel.onEvent(
                                AvailabilityEvent.SetTime(
                                    h,
                                    m,
                                ),
                            )
                        },
                        onStart = { viewModel.onEvent(AvailabilityEvent.StartAvailabilityAsHost) },
                        isStartLoading =
                            state.actionState is AvailabilityActionState.Loading &&
                                    state.actionState.action == AvailabilityAction.START_AVAILABILITY,
                    )
                }
            }

            if (!showAvailabilityContent) {
                return@Column
            }

            Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HostStartComponent(
    initialDateMillis: Long,
    initialHour: Int,
    initialMinute: Int,
    onDateChanged: (Long) -> Unit,
    onTimeChanged: (hour: Int, minute: Int) -> Unit,
    onStart: () -> Unit,
    isStartLoading: Boolean,
) {
    val millisPerDay = 24L * 60L * 60L * 1000L
    val todayUtcStartMillis = remember { (Clock.System.now().toEpochMilliseconds() / millisPerDay) * millisPerDay }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var selectedDateMillis by remember(initialDateMillis) { mutableStateOf(initialDateMillis) }
    var selectedHour by remember(initialHour) { mutableStateOf(initialHour) }
    var selectedMinute by remember(initialMinute) { mutableStateOf(initialMinute) }
    val dateFieldInteraction = remember { MutableInteractionSource() }
    val timeFieldInteraction = remember { MutableInteractionSource() }
    val isDateFieldPressed by dateFieldInteraction.collectIsPressedAsState()
    val isTimeFieldPressed by timeFieldInteraction.collectIsPressedAsState()

    val timePickerState =
        rememberTimePickerState(
            initialHour = selectedHour,
            initialMinute = selectedMinute,
            is24Hour = true,
        )

    val datePickerState =
        rememberDatePickerState(
            initialSelectedDateMillis = selectedDateMillis,
            selectableDates =
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                        return utcTimeMillis >= todayUtcStartMillis
                    }
                },
        )

    LaunchedEffect(selectedHour, selectedMinute) {
        onTimeChanged(selectedHour, selectedMinute)
    }

    LaunchedEffect(selectedDateMillis) {
        onDateChanged(selectedDateMillis)
    }

    LaunchedEffect(isDateFieldPressed, isStartLoading) {
        if (isDateFieldPressed && !isStartLoading) {
            showDatePicker = true
        }
    }

    LaunchedEffect(isTimeFieldPressed, isStartLoading) {
        if (isTimeFieldPressed && !isStartLoading) {
            showTimePicker = true
        }
    }
    Surface(
        modifier = Modifier.fillMaxSize().padding(top = DimensionsImplementation.spacing.spacingXS),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
        color = Color.White,
        shadowElevation = DimensionsImplementation.spacing.spacing3XS,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(DimensionsImplementation.spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(Res.string.availability_host_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.DarkGray,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
            Text(
                text = stringResource(Res.string.availability_schedule_for_today),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
            ) {
                OutlinedTextField(
                    colors =
                        TextFieldDefaults.colors(
                            focusedIndicatorColor = Color(0xFF3F8F41),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedLabelColor = Color(0xFF3F8F41),
                        ),
                    modifier = Modifier.weight(1f),
                    value = formatDateForHostCard(selectedDateMillis),
                    onValueChange = {},
                    readOnly = true,
                    enabled = !isStartLoading,
                    interactionSource = dateFieldInteraction,
                    label = { Text("Datum") },
                    placeholder = { Text("Datum waehlen") },
                    singleLine = true,
                )
                OutlinedTextField(
                    colors =
                        TextFieldDefaults.colors(
                            focusedIndicatorColor = Color(0xFF3F8F41),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedLabelColor = Color(0xFF3F8F41),
                        ),
                    modifier = Modifier.weight(1f),
                    value = formatTimeForHostCard(selectedHour, selectedMinute),
                    onValueChange = {},
                    readOnly = true,
                    enabled = !isStartLoading,
                    interactionSource = timeFieldInteraction,
                    label = { Text("Zeit") },
                    placeholder = { Text("Zeit waehlen") },
                    singleLine = true,
                )
            }

            if (showDatePicker) {
                DatePickerDialog(
                    onDismissRequest = { showDatePicker = false },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                selectedDateMillis = datePickerState.selectedDateMillis ?: todayUtcStartMillis
                                showDatePicker = false
                            },
                        ) {
                            Text("OK")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDatePicker = false }) {
                            Text("Abbrechen")
                        }
                    },
                ) {
                    DatePicker(state = datePickerState)
                }
            }
            if (showTimePicker) {
                AlertDialog(
                    onDismissRequest = { showTimePicker = false },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                selectedHour = timePickerState.hour
                                selectedMinute = timePickerState.minute
                                showTimePicker = false
                            },
                        ) {
                            Text("OK")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showTimePicker = false }) {
                            Text("Abbrechen")
                        }
                    },
                    text = {
                        TimePickerComponent(timePickerState = timePickerState)
                    },
                )
            }

            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingM))
            PrimaryButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.availability_start),
                onClick = onStart,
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

    val isUiLocked = hasUserVoted || isVoteLoading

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
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
        ) {
            Text(
                text = stringResource(Res.string.availability_join),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = scheduledTimeLabel,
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


@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerComponent(timePickerState: TimePickerState) {
    TimePicker(
        layoutType = TimePickerLayoutType.Vertical,
        state = timePickerState,
        colors =
            TimePickerDefaults.colors(
                selectorColor = Color(0xFF81C784),
                timeSelectorSelectedContainerColor = Color(0xFF81C784),
                timeSelectorSelectedContentColor = Color.White,
            ),
    )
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
                text = stringResource(Res.string.availability_results, time),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            if (yesPlayers.isNotEmpty()) {
                Text(
                    text = stringResource(Res.string.availability_yes_players),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                PlayerNameList(
                    playerNames = yesPlayers,
                    textColor = AvailabilityAcceptedColor,
                )
            }
            if (noPlayers.isNotEmpty()) {
                Text(
                    text = stringResource(Res.string.availability_no_players),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AvailabilityDeclinedColor,
                )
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
        modifier = Modifier.fillMaxWidth(),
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

private fun formatDateForHostCard(utcMillis: Long): String {
    val localDate = Instant.fromEpochMilliseconds(utcMillis).toLocalDateTime(TimeZone.currentSystemDefault()).date
    val day = localDate.day.toString().padStart(2, '0')
    val month = localDate.month.number.toString().padStart(2, '0')
    val year = localDate.year.toString()
    return "$day.$month.$year"
}

private fun formatTimeForHostCard(hour: Int, minute: Int): String {
    return "${hour.toString().padStart(2, '0')}:${minute.toString().padStart(2, '0')}"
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
