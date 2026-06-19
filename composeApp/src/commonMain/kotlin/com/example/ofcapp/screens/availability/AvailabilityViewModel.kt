package com.example.ofcapp.screens.availability

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.usecases.AvailabilityVoteEntry
import com.example.ofcapp.usecases.EndAvailabilityAsHostUseCase
import com.example.ofcapp.usecases.HasUserVotedAvailabilityUseCase
import com.example.ofcapp.usecases.IsCurrentUserHostAvailabilityUseCase
import com.example.ofcapp.usecases.LoadCurrentUserAvailabilityVoteUseCase
import com.example.ofcapp.usecases.ObserveAvailabilityStateUseCase
import com.example.ofcapp.usecases.StartAvailabilityAsHostUseCase
import com.example.ofcapp.usecases.SubmitAvailabilityVoteUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Instant

class AvailabilityViewModel(
    private val startAvailabilityAsHostUseCase: StartAvailabilityAsHostUseCase,
    private val submitAvailabilityVoteUseCase: SubmitAvailabilityVoteUseCase,
    private val observeAvailabilityStateUseCase: ObserveAvailabilityStateUseCase,
    private val endAvailabilityAsHostUseCase: EndAvailabilityAsHostUseCase,
    private val hasUserVotedAvailabilityUseCase: HasUserVotedAvailabilityUseCase,
    private val loadCurrentUserAvailabilityVoteUseCase: LoadCurrentUserAvailabilityVoteUseCase,
    private val isCurrentUserHostAvailabilityUseCase: IsCurrentUserHostAvailabilityUseCase,
) : BaseViewModel<AvailabilityViewState, AvailabilityEvent>(
    initialState = AvailabilityViewState(),
) {
    private var voteStatusJob: Job? = null
    private var participantsObserverJob: Job? = null

    init {
        observeAvailableParticipants()
        resolveHostStatus()
        observeAvailabilityState()
    }

    private fun observeAvailableParticipants() {
        participantsObserverJob?.cancel()
        participantsObserverJob =
            viewModelScope.launch {
                PlayerDirectory.observeCurrentClubPlayers().collect { players ->
                    updateState {
                        val normalizedAvailable = players.distinct()
                        val normalizedSelected =
                            if (!votingStatus.isAvailabilityActive) {
                                selectedParticipants
                                    .filter { it in normalizedAvailable }
                                    .distinct()
                            } else {
                                selectedParticipants
                            }

                        copy(
                            availableParticipants = normalizedAvailable,
                            selectedParticipants = normalizedSelected,
                        )
                    }
                }
            }
    }

    override fun onEvent(event: AvailabilityEvent) {
        when (event) {
            is AvailabilityEvent.SetTime -> {
                updateState {
                    copy(
                        timeSelection = timeSelection.copy(
                            selectedHour = event.hour,
                            selectedMinute = event.minute,
                        ),
                    )
                }
            }
            is AvailabilityEvent.SetDate -> {
                updateState {
                    copy(
                        timeSelection = timeSelection.copy(
                            selectedDateMillis = event.utcDateMillis,
                        ),
                    )
                }
            }
            is AvailabilityEvent.SetNotificationBody -> {
                updateState {
                    copy(notificationBody = event.value)
                }
            }
            AvailabilityEvent.StartAvailabilityAsHost -> startAvailabilityAsHost()
            AvailabilityEvent.SubmitYesVote -> submitVote(willPlay = true)
            AvailabilityEvent.SubmitNoVote -> submitVote(willPlay = false)
            AvailabilityEvent.EndAvailabilityAsHost -> endAvailabilityAsHost()
            AvailabilityEvent.ConsumeActionState -> consumeActionState()
        }
    }

    private fun resolveHostStatus() {
        viewModelScope.launch {
            val result = isCurrentUserHostAvailabilityUseCase()
            result
                .onSuccess { isHost ->
                    updateState {
                        copy(
                            isCurrentUserHost = isHost,
                            isHostStatusResolved = true,
                        )
                    }
                }
                .onFailure {
                    updateState {
                        copy(
                            isCurrentUserHost = false,
                            isHostStatusResolved = true,
                        )
                    }
                }
        }
    }

    private fun observeAvailabilityState() {
        viewModelScope.launch {
            observeAvailabilityStateUseCase().collect { result ->
                result
                    .onSuccess { session ->
                        val sortedVotes =
                            session.votes.sortedWith(
                                compareBy<AvailabilityVoteEntry> { it.playerName.lowercase() }
                                    .thenBy { it.createdAtMs },
                            )

                        val yesNames =
                            sortedVotes
                                .filter { it.willPlay }
                                .map { it.playerName }

                        val noNames =
                            sortedVotes
                                .filterNot { it.willPlay }
                                .map { it.playerName }

                        updateState {
                            copy(
                                currentRoundId = session.roundId.ifBlank { null },
                                selectedParticipants = session.selectedParticipants,
                                timeSelection = state.timeSelection.copy(
                                    scheduledTimeLabel =
                                    session.scheduledTimeLabel.ifBlank {
                                        formatAvailabilityLabel(
                                            dateMillis = session.scheduledDateMillis,
                                            hour = session.scheduledHour,
                                            minute = session.scheduledMinute,
                                        )
                                    },
                                    selectedDateMillis = session.scheduledDateMillis,
                                ),
                                votingStatus = state.votingStatus.copy(
                                    isAvailabilityActive = session.isActive,
                                    yesVoterNames = yesNames,
                                    noVoterNames = noNames,
                                ),
                                actionState = AvailabilityActionState.Success(AvailabilityAction.OBSERVE_AVAILABILITY),
                                lastErrorMessage = null,
                            )
                        }

                        if (session.isActive) {
                            resolveHasUserVotedAndVoteChoice()
                        } else {
                            voteStatusJob?.cancel()
                            updateState {
                                copy(
                                    votingStatus = state.votingStatus.copy(
                                        hasUserVoted = false,
                                        userVote = null,
                                    ),
                                )
                            }
                        }
                    }
                    .onFailure { throwable ->
                        updateFailureState(AvailabilityAction.OBSERVE_AVAILABILITY, throwable)
                    }
            }
        }
    }

    private fun resolveHasUserVotedAndVoteChoice() {
        voteStatusJob?.cancel()
        voteStatusJob =
            viewModelScope.launch {
                val hasVotedResult = hasUserVotedAvailabilityUseCase()
                val currentVoteResult = loadCurrentUserAvailabilityVoteUseCase()

                val hasVoted = hasVotedResult.getOrDefault(false)
                val currentVote = currentVoteResult.getOrNull()

                updateState {
                    copy(
                        votingStatus = state.votingStatus.copy(
                            hasUserVoted = hasVoted,
                            userVote = currentVote,
                        ),
                    )
                }
            }
    }

    private fun startAvailabilityAsHost() {
        viewModelScope.launch {
            if (!state.isHostStatusResolved) {
                updateFailureState(
                    AvailabilityAction.START_AVAILABILITY,
                    IllegalStateException("Host-Status wird noch geladen. Bitte kurz warten."),
                )
                return@launch
            }

            if (!state.isCurrentUserHost) {
                updateFailureState(
                    AvailabilityAction.START_AVAILABILITY,
                    IllegalStateException("Nur der Host darf eine Verfuegbarkeits-Umfrage starten."),
                )
                return@launch
            }

            setLoading(AvailabilityAction.START_AVAILABILITY)
            val scheduledLabel = formatAvailabilityLabel(
                dateMillis = state.timeSelection.selectedDateMillis,
                hour = state.timeSelection.selectedHour,
                minute = state.timeSelection.selectedMinute,
            )
            val displayLabel = formatScheduledTimeForDisplay(scheduledLabel)
            val resolvedNotificationBody = state.notificationBody.trim().ifBlank {
                buildDefaultAvailabilityNotificationBody(displayLabel)
            }
            val result =
                startAvailabilityAsHostUseCase(
                    hour = state.timeSelection.selectedHour,
                    minute = state.timeSelection.selectedMinute,
                    dateMillis = state.timeSelection.selectedDateMillis,
                    notificationTitle = displayLabel,
                    notificationBody = resolvedNotificationBody,
                )
            handleResult(AvailabilityAction.START_AVAILABILITY, result)
        }
    }

    private fun submitVote(willPlay: Boolean) {
        viewModelScope.launch {
            if (!state.votingStatus.isAvailabilityActive) {
                updateFailureState(
                    AvailabilityAction.SUBMIT_VOTE,
                    IllegalStateException("Aktuell laeuft keine Verfuegbarkeits-Umfrage."),
                )
                return@launch
            }

            if (state.votingStatus.hasUserVoted || state.votingStatus.userVote != null) {
                updateFailureState(
                    AvailabilityAction.SUBMIT_VOTE,
                    IllegalStateException("Du hast bereits abgestimmt und kannst deine Stimme nicht mehr aendern."),
                )
                return@launch
            }

            val currentActionState = state.actionState
            val isSubmitting =
                currentActionState is AvailabilityActionState.Loading &&
                    currentActionState.action == AvailabilityAction.SUBMIT_VOTE
            if (isSubmitting) {
                return@launch
            }

            setLoading(AvailabilityAction.SUBMIT_VOTE)
            val result = submitAvailabilityVoteUseCase(willPlay)
            handleResult(AvailabilityAction.SUBMIT_VOTE, result) {
                updateState {
                    copy(
                        votingStatus = state.votingStatus.copy(
                            hasUserVoted = true,
                            userVote = willPlay,
                        ),
                    )
                }
            }
        }
    }

    private fun endAvailabilityAsHost() {
        viewModelScope.launch {
            if (!state.isCurrentUserHost) {
                updateFailureState(
                    AvailabilityAction.END_AVAILABILITY,
                    IllegalStateException("Nur der Host darf die Umfrage beenden."),
                )
                return@launch
            }

            setLoading(AvailabilityAction.END_AVAILABILITY)
            val result = endAvailabilityAsHostUseCase()
            handleResult(AvailabilityAction.END_AVAILABILITY, result)
        }
    }

    private fun consumeActionState() {
        updateState {
            copy(
                actionState = AvailabilityActionState.Idle,
                lastErrorMessage = null,
            )
        }
    }

    private fun setLoading(action: AvailabilityAction) {
        updateState {
            copy(
                actionState = AvailabilityActionState.Loading(action),
                lastErrorMessage = null,
            )
        }
    }

    private fun <T> handleResult(
        action: AvailabilityAction,
        result: Result<T>,
        onSuccess: (T) -> Unit = {},
    ) {
        result
            .onSuccess { value ->
                onSuccess(value)
                updateState {
                    copy(
                        actionState = AvailabilityActionState.Success(action),
                        lastErrorMessage = null,
                    )
                }
            }
            .onFailure { throwable ->
                updateFailureState(action, throwable)
            }
    }

    private fun updateFailureState(
        action: AvailabilityAction,
        throwable: Throwable,
    ) {
        val message = throwable.message ?: "Unbekannter Fehler"
        updateState {
            copy(
                actionState = AvailabilityActionState.Failure(action, message),
                lastErrorMessage = message,
            )
        }
    }
}

private fun formatAvailabilityLabel(
    dateMillis: Long,
    hour: Int,
    minute: Int,
): String {
    val localDate = Instant.fromEpochMilliseconds(dateMillis).toLocalDateTime(TimeZone.currentSystemDefault()).date
    val day = localDate.day.toString().padStart(2, '0')
    val month = localDate.month.number.toString().padStart(2, '0')
    val year = localDate.year
    return "$day.$month.$year ${hour.to2Digits()}:${minute.to2Digits()} Uhr"
}

private fun Int.to2Digits(): String = toString().padStart(2, '0')

private fun buildDefaultAvailabilityNotificationBody(scheduledLabel: String): String = "Treffpunkt: $scheduledLabel?"

/**
 * Formats a raw date/time label for display in active cards.
 * Converts absolute date strings to "Heute um HH:mm Uhr" / "Morgen um HH:mm Uhr" when applicable.
 */
internal fun formatScheduledTimeForDisplay(label: String): String {
    val trimmed = label.trim()
    if (trimmed.isEmpty()) return trimmed

    val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    val tomorrow = Clock.System.now().plus(24.hours).toLocalDateTime(TimeZone.currentSystemDefault()).date
    val todayString =
        "${today.day.toString().padStart(2, '0')}.${today.month.number.toString().padStart(2, '0')}.${today.year}"
    val tomorrowString =
        "${tomorrow.day.toString().padStart(2, '0')}.${tomorrow.month.number.toString().padStart(2, '0')}.${tomorrow.year}"

    val dateTimePattern = Regex("^(\\d{2}\\.\\d{2}\\.\\d{4})\\s+(\\d{2}:\\d{2})(?:\\s*Uhr)?$", RegexOption.IGNORE_CASE)
    val todayPattern = Regex("^Heute(?:\\s+um)?\\s+(\\d{2}:\\d{2})(?:\\s*Uhr)?$", RegexOption.IGNORE_CASE)
    val tomorrowPattern = Regex("^Morgen(?:\\s+um)?\\s+(\\d{2}:\\d{2})(?:\\s*Uhr)?$", RegexOption.IGNORE_CASE)

    val dateTimeMatch = dateTimePattern.matchEntire(trimmed)
    if (dateTimeMatch != null) {
        val (datePart, timePart) = dateTimeMatch.destructured
        return when (datePart) {
            todayString -> "Heute um $timePart Uhr"
            tomorrowString -> "Morgen um $timePart Uhr"
            else -> "$datePart $timePart Uhr"
        }
    }

    val todayMatch = todayPattern.matchEntire(trimmed)
    if (todayMatch != null) {
        return "Heute um ${todayMatch.groupValues[1]} Uhr"
    }

    val tomorrowMatch = tomorrowPattern.matchEntire(trimmed)
    if (tomorrowMatch != null) {
        return "Morgen um ${tomorrowMatch.groupValues[1]} Uhr"
    }

    return trimmed
}
