package com.example.ofcapp.firebase

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.usecases.EndPollUseCase
import com.example.ofcapp.usecases.HasUserVotedUseCase
import com.example.ofcapp.usecases.IsCurrentUserHostUseCase
import com.example.ofcapp.usecases.ObservePollStateUseCase
import com.example.ofcapp.usecases.ResetAllRatingsAsHostUseCase
import com.example.ofcapp.usecases.StartPollAsHostUseCase
import com.example.ofcapp.usecases.SubmitRatingsUseCase
import com.example.ofcapp.utils.AppColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

class PollViewModel(
    private val startPollAsHostUseCase: StartPollAsHostUseCase,
    private val submitRatingsUseCase: SubmitRatingsUseCase,
    private val observePollStateUseCase: ObservePollStateUseCase,
    private val endPollUseCase: EndPollUseCase,
    private val resetAllRatingsAsHostUseCase: ResetAllRatingsAsHostUseCase,
    private val hasUserVotedUseCase: HasUserVotedUseCase,
    private val isCurrentUserHostUseCase: IsCurrentUserHostUseCase,
) : BaseViewModel<PollViewState, PollEvent>(
    initialState = PollViewState(),
) {
    private var countdownJob: Job? = null
    private var voteStatusJob: Job? = null
    private var participantsObserverJob: Job? = null

    init {
        observeAvailableParticipants()
        resolveHostStatus()
        observePollState()
    }

    // Hier landen alle Events, die aus der UI (Compose) abgefeuert werden
    override fun onEvent(event: PollEvent) {
        when (event) {
            PollEvent.StartPollAsHost -> startPollAsHost()
            PollEvent.EndPollAsHost -> endPollAsHost()
            PollEvent.ResetAllRatingsAsHost -> resetAllRatingsAsHost()
            is PollEvent.ToggleParticipantSelection -> toggleParticipantSelection(event.playerName)
            PollEvent.SelectAllParticipants -> selectAllParticipants()
            PollEvent.ClearParticipantSelection -> clearParticipantSelection()
            is PollEvent.SubmitRatings -> submitRatings(event.ratings)
            PollEvent.RefreshVoteStatus -> refreshVoteStatus()
            PollEvent.ConsumeActionState -> consumeActionState()
        }
    }

    // --- LAYOUT HELPERS ---

    /**
     * Bestimmt, ob zwei Spalten für die Teilnehmerliste verwendet werden sollen.
     * Berücksichtigt Desktop-Ansicht, verfügbare Breite und Anzahl der Teilnehmer.
     */
    internal fun shouldUseTwoColumns(
        isDesktopTarget: Boolean,
        maxWidth: Dp,
        participantCount: Int,
    ): Boolean = isDesktopTarget && maxWidth >= 560.dp && participantCount > 1

    /**
     * Color States für das Participant Item Card basierend auf Selection-Status.
     */
    internal data class ParticipantItemColorState(val backgroundColor: Color, val borderColor: Color, val textColor: Color, val isBold: Boolean)

    internal fun calculateParticipantItemColors(isSelected: Boolean): ParticipantItemColorState {
        val greenColor = AppColors.PrimaryGreen
        return if (isSelected) {
            ParticipantItemColorState(
                backgroundColor = greenColor.copy(alpha = 0.12f),
                borderColor = greenColor,
                textColor = greenColor,
                isBold = true,
            )
        } else {
            ParticipantItemColorState(
                backgroundColor = Color.White,
                borderColor = Color.LightGray.copy(alpha = 0.4f),
                textColor = Color.Unspecified,
                isBold = false,
            )
        }
    }
    private fun refreshVoteStatus() {
        if (!state.votingStatus.isVotingActive) {
            updateState {
                copy(
                    votingStatus = state.votingStatus.copy(
                        hasUserVoted = false,
                        isVoteStatusResolved = true,
                    ),
                )
            }
            return
        }
        resolveHasUserVoted()
    }

    private fun toggleParticipantSelection(playerName: String) {
        if (!state.isCurrentUserHost || state.votingStatus.isVotingActive) return

        val normalizedName = playerName.trim()
        if (normalizedName.isEmpty() || normalizedName !in state.availableParticipants) return

        updateState {
            val updatedParticipants =
                if (normalizedName in selectedParticipants) {
                    selectedParticipants - normalizedName
                } else {
                    (selectedParticipants + normalizedName)
                        .distinct()
                        .sortedBy { participant -> availableParticipants.indexOf(participant) }
                }
            copy(selectedParticipants = updatedParticipants)
        }
    }

    private fun selectAllParticipants() {
        if (!state.isCurrentUserHost || state.votingStatus.isVotingActive) return
        updateState { copy(selectedParticipants = availableParticipants) }
    }

    private fun clearParticipantSelection() {
        if (!state.isCurrentUserHost || state.votingStatus.isVotingActive) return
        updateState { copy(selectedParticipants = emptyList()) }
    }

    private fun observeAvailableParticipants() {
        participantsObserverJob?.cancel()
        participantsObserverJob =
            viewModelScope.launch {
                PlayerDirectory.observeCurrentClubPlayers().collect { players ->
                    updateState {
                        val normalizedAvailable = players.distinct()
                        val hadNoParticipantsBefore = availableParticipants.isEmpty()
                        val normalizedSelected =
                            selectedParticipants
                                .filter { it in normalizedAvailable }
                                .distinct()

                        val nextSelectedParticipants =
                            if (!votingStatus.isVotingActive &&
                                hadNoParticipantsBefore &&
                                normalizedSelected.isEmpty() &&
                                normalizedAvailable.isNotEmpty()
                            ) {
                                normalizedAvailable
                            } else {
                                normalizedSelected
                            }

                        copy(
                            availableParticipants = normalizedAvailable,
                            selectedParticipants = nextSelectedParticipants,
                        )
                    }
                }
            }
    }

    private fun resolveHostStatus() {
        viewModelScope.launch {
            val result = isCurrentUserHostUseCase()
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

    private fun consumeActionState() {
        updateState {
            copy(
                actionState = PollActionState.Idle,
                lastErrorMessage = null,
            )
        }
    }

    private fun startPollAsHost() {
        viewModelScope.launch {
            if (!state.isHostStatusResolved) {
                updateFailureState(
                    PollAction.START_POLL,
                    IllegalStateException("Host-Status wird noch geladen. Bitte kurz warten."),
                )
                return@launch
            }

            if (!state.isCurrentUserHost) {
                updateFailureState(
                    PollAction.START_POLL,
                    IllegalStateException("Nur der Host darf eine neue Runde starten."),
                )
                return@launch
            }

            setLoading(PollAction.START_POLL)

            if (state.selectedParticipants.isEmpty()) {
                updateFailureState(
                    PollAction.START_POLL,
                    IllegalStateException("Bitte wähle mindestens einen Teilnehmer für die Umfrage aus."),
                )
                return@launch
            }

            val result = startPollAsHostUseCase(selectedParticipants = state.selectedParticipants)
            handleResult(action = PollAction.START_POLL, result = result) { endTimeMs ->
                println("Umfrage erfolgreich gestartet bis: $endTimeMs")
            }
        }
    }

    private fun endPollAsHost() {
        viewModelScope.launch {
            if (!state.isCurrentUserHost) {
                updateFailureState(
                    PollAction.END_POLL,
                    IllegalStateException("Nur der Host darf die Umfrage beenden."),
                )
                return@launch
            }

            setLoading(PollAction.END_POLL)
            val result = endPollUseCase()
            handleResult(PollAction.END_POLL, result)
        }
    }

    private fun resetAllRatingsAsHost() {
        viewModelScope.launch {
            if (!state.isCurrentUserHost) {
                updateFailureState(
                    PollAction.RESET_RATINGS,
                    IllegalStateException("Nur der Host darf alle Bewertungen löschen."),
                )
                return@launch
            }

            setLoading(PollAction.RESET_RATINGS)
            val result = resetAllRatingsAsHostUseCase()
            handleResult(PollAction.RESET_RATINGS, result) {
                updateState {
                    copy(
                        votingStatus = state.votingStatus.copy(
                            hasUserVoted = false,
                            isVoteStatusResolved = true,
                            timeLeftSeconds = 0,
                        ),
                    )
                }
            }
        }
    }

    private fun submitRatings(ratingsMap: Map<String, Int>) {
        viewModelScope.launch {
            if (!state.votingStatus.isVoteStatusResolved) {
                updateFailureState(
                    PollAction.SUBMIT_RATINGS,
                    IllegalStateException("Vote-Status wird noch geladen. Bitte kurz warten."),
                )
                return@launch
            }

            if (state.votingStatus.isVotingActive && state.votingStatus.hasUserVoted) {
                updateFailureState(
                    PollAction.SUBMIT_RATINGS,
                    IllegalStateException("Du hast bereits abgestimmt. Bitte warte bis der Timer abgelaufen ist."),
                )
                return@launch
            }

            setLoading(PollAction.SUBMIT_RATINGS)

            val result = submitRatingsUseCase(ratingsMap)
            handleResult(action = PollAction.SUBMIT_RATINGS, result = result) {
                updateState {
                    copy(
                        votingStatus = state.votingStatus.copy(
                            hasUserVoted = true,
                            isVoteStatusResolved = true,
                        ),
                    )
                }
            }
        }
    }

    private fun observePollState() {
        viewModelScope.launch {
            observePollStateUseCase().collect { result ->
                result
                    .onSuccess { pollSession ->
                        if (pollSession.isActive) {
                            val isNewRound = state.currentPollId != pollSession.pollId
                            // Sofort: Setze isVotingActive, aber resolveHasUserVoted weiterhin async
                            updateState {
                                copy(
                                    selectedParticipants = pollSession.selectedParticipants,
                                    currentPollId = pollSession.pollId,
                                    votingStatus = state.votingStatus.copy(
                                        isVotingActive = true,
                                        hasUserVoted = if (isNewRound) false else state.votingStatus.hasUserVoted,
                                        isVoteStatusResolved = if (isNewRound) false else state.votingStatus.isVoteStatusResolved,
                                    ),
                                    actionState = PollActionState.Success(PollAction.OBSERVE_POLL),
                                    lastErrorMessage = null,
                                )
                            }
                            // Parallel: Vote-Status auflösen
                            resolveHasUserVoted()
                            startLocalCountdown(pollSession.endTimeMs)
                        } else {
                            updateState {
                                copy(
                                    selectedParticipants = pollSession.selectedParticipants,
                                    currentPollId = pollSession.pollId,
                                    votingStatus = VotingStatus.idle(),
                                    actionState = PollActionState.Success(PollAction.OBSERVE_POLL),
                                    lastErrorMessage = null,
                                )
                            }
                            voteStatusJob?.cancel()
                            countdownJob?.cancel()
                        }
                    }
                    .onFailure { throwable ->
                        updateFailureState(PollAction.OBSERVE_POLL, throwable)
                    }
            }
        }
    }

    private fun resolveHasUserVoted() {
        voteStatusJob?.cancel()

        voteStatusJob =
            viewModelScope.launch {
                val result = hasUserVotedUseCase()
                result
                    .onSuccess { hasVoted ->
                        updateState {
                            copy(
                                votingStatus = state.votingStatus.copy(
                                    hasUserVoted = hasVoted,
                                    isVoteStatusResolved = true,
                                ),
                            )
                        }
                    }
                    .onFailure {
                        updateState {
                            copy(
                                votingStatus = state.votingStatus.copy(
                                    hasUserVoted = true,
                                    isVoteStatusResolved = true,
                                ),
                            )
                        }
                    }
            }
    }

    private fun startLocalCountdown(endTimeMs: Long) {
        countdownJob?.cancel()

        countdownJob =
            viewModelScope.launch {
                while (true) {
                    val nowMs = Clock.System.now().toEpochMilliseconds()
                    val remainingMs = endTimeMs - nowMs

                    if (remainingMs > 0) {
                        updateState {
                            copy(
                                votingStatus = state.votingStatus.copy(
                                    timeLeftSeconds = (remainingMs / 1000).toInt(),
                                ),
                            )
                        }
                        delay(1000.milliseconds)
                    } else {
                        updateState {
                            copy(
                                votingStatus = state.votingStatus.copy(
                                    timeLeftSeconds = 0,
                                ),
                            )
                        }

                        if (state.isCurrentUserHost) {
                            val result = endPollUseCase()
                            handleResult(PollAction.END_POLL, result)
                        }
                        break
                    }
                }
            }
    }

    private fun setLoading(action: PollAction) {
        updateState {
            copy(
                actionState = PollActionState.Loading(action),
                lastErrorMessage = null,
            )
        }
    }

    private fun <T> handleResult(
        action: PollAction,
        result: Result<T>,
        onSuccess: (T) -> Unit = {},
    ) {
        result
            .onSuccess { value ->
                onSuccess(value)
                updateState {
                    copy(
                        actionState = PollActionState.Success(action),
                        lastErrorMessage = null,
                    )
                }
            }
            .onFailure { throwable ->
                updateFailureState(action, throwable)
            }
    }

    private fun updateFailureState(
        action: PollAction,
        throwable: Throwable,
    ) {
        val message = throwable.message ?: "Unbekannter Fehler"
        println("Fehler bei $action: $message")

        updateState {
            copy(
                actionState = PollActionState.Failure(action, message),
                lastErrorMessage = message,
            )
        }
    }
}
