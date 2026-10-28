package com.example.ofcapp.firebase

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.viewModelScope
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.PollAnalyticsEvent
import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.domain.model.VotingEndOption
import com.example.ofcapp.domain.model.isVotingSessionActive
import com.example.ofcapp.domain.usecase.login.RestoreSessionUseCase
import com.example.ofcapp.domain.usecase.poll.EndPollUseCase
import com.example.ofcapp.domain.usecase.poll.HasUserVotedUseCase
import com.example.ofcapp.domain.usecase.poll.IsCurrentUserHostUseCase
import com.example.ofcapp.domain.usecase.poll.ObservePollStateUseCase
import com.example.ofcapp.domain.usecase.poll.ResetAllRatingsAsHostUseCase
import com.example.ofcapp.domain.usecase.poll.StartPollAsHostUseCase
import com.example.ofcapp.domain.usecase.poll.SubmitRatingsUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.coroutines.coroutineContext
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

class PollViewModel(
    private val restoreSessionUseCase: RestoreSessionUseCase,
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
    private var hostStatusJob: Job? = null

    init {
        observeAvailableParticipants()
        observeHostStatus()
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
            is PollEvent.SelectEndOption -> {
                if (state.canEditParticipants) updateState { copy(endOption = event.option) }
            }
            PollEvent.ResetEndOption -> updateState { copy(endOption = VotingEndOption.AFTER_FIVE_MINUTES) }
            is PollEvent.SubmitRatings -> submitRatings(event.ratings)
            PollEvent.RefreshVoteStatus -> refreshVoteStatus()
            PollEvent.RefreshHostStatus -> resolveHostStatus()
            PollEvent.ConsumeActionState -> consumeActionState()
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
        if (!state.canEditParticipants) return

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
        if (!state.canEditParticipants) return
        updateState { copy(selectedParticipants = availableParticipants) }
    }

    private fun clearParticipantSelection() {
        if (!state.canEditParticipants) return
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

    private fun observeHostStatus() {
        viewModelScope.launch {
            combine(
                snapshotFlow { LoginSessionStore.currentSession },
                PlayerDirectory.observeCurrentClubHosts(),
            ) { sessionContext, hosts -> sessionContext to hosts }
                .collect { resolveHostStatus() }
        }
    }

    private fun resolveHostStatus() {
        hostStatusJob?.cancel()
        updateState { copy(isCurrentUserHost = false, isHostStatusResolved = false, hostStatusError = null) }
        hostStatusJob = viewModelScope.launch {
            val sessionResult = restoreSessionUseCase()
            coroutineContext.ensureActive()
            val session = sessionResult.getOrElse {
                updateHostStatusFailure(it)
                return@launch
            }
            if (session == null) {
                updateHostStatusFailure(IllegalStateException("Deine Sitzung ist nicht verfügbar. Bitte melde dich erneut an."))
                return@launch
            }
            val hostResult = isCurrentUserHostUseCase()
            coroutineContext.ensureActive()
            hostResult
                .onSuccess { isHost ->
                    updateState {
                        copy(
                            currentPlayerName = session.playerName,
                            isCurrentUserHost = isHost,
                            isHostStatusResolved = true,
                            hostStatusError = null,
                        )
                    }
                }
                .onFailure { updateHostStatusFailure(it) }
        }
    }

    private fun updateHostStatusFailure(throwable: Throwable) {
        if (throwable is CancellationException) throw throwable
        val message = throwable.message ?: "Host-Berechtigung konnte nicht geprüft werden."
        println("Fehler bei Host-Prüfung: $message")
        updateState { copy(isCurrentUserHost = false, isHostStatusResolved = true, hostStatusError = message) }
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

            val result = startPollAsHostUseCase(
                durationMs = state.endOption.durationMs,
                selectedParticipants = state.selectedParticipants,
            )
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
                    IllegalStateException("Du hast bereits abgestimmt."),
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
                        if (isVotingSessionActive(pollSession.isActive, pollSession.endTimeMs, Clock.System.now().toEpochMilliseconds())) {
                            val isNewRound = state.currentPollId != pollSession.pollId
                            // Sofort: Setze isVotingActive, aber resolveHasUserVoted weiterhin async
                            updateState {
                                copy(
                                    selectedParticipants = pollSession.selectedParticipants,
                                    currentPollId = pollSession.pollId,
                                    creatorPlayerName = pollSession.creatorPlayerName,
                                    pollEndTimeMs = pollSession.endTimeMs,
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
                            if (pollSession.endTimeMs > 0) {
                                startLocalCountdown(pollSession.endTimeMs)
                            } else {
                                countdownJob?.cancel()
                                updateState { copy(votingStatus = votingStatus.copy(timeLeftSeconds = 0)) }
                            }
                        } else {
                            updateState {
                                copy(
                                    selectedParticipants = pollSession.selectedParticipants,
                                    currentPollId = pollSession.pollId,
                                    creatorPlayerName = pollSession.creatorPlayerName,
                                    pollEndTimeMs = 0L,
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
                                    isVotingActive = false,
                                ),
                            )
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
                if (action == PollAction.START_POLL) AnalyticsManager.logEvent(PollAnalyticsEvent.ROUND_STARTED)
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
