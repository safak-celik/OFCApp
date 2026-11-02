package com.example.ofcapp.firebase

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.PotdAnalyticsEvent
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.domain.model.VotingEndOption
import com.example.ofcapp.domain.model.isVotingSessionActive
import com.example.ofcapp.domain.usecase.login.RestoreSessionUseCase
import com.example.ofcapp.domain.usecase.potd.EndPotdAsHostUseCase
import com.example.ofcapp.domain.usecase.potd.HasUserVotedPotdUseCase
import com.example.ofcapp.domain.usecase.potd.IsCurrentUserHostPotdUseCase
import com.example.ofcapp.domain.usecase.potd.ObservePotdStateUseCase
import com.example.ofcapp.domain.usecase.potd.StartPotdAsHostUseCase
import com.example.ofcapp.domain.usecase.potd.SubmitPotdVoteUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

class PotdViewModel(
    private val restoreSessionUseCase: RestoreSessionUseCase,
    private val startPotdAsHostUseCase: StartPotdAsHostUseCase,
    private val submitPotdVoteUseCase: SubmitPotdVoteUseCase,
    private val observePotdStateUseCase: ObservePotdStateUseCase,
    private val endPotdAsHostUseCase: EndPotdAsHostUseCase,
    private val hasUserVotedPotdUseCase: HasUserVotedPotdUseCase,
    private val isCurrentUserHostPotdUseCase: IsCurrentUserHostPotdUseCase,
) : BaseViewModel<PotdViewState, PotdEvent>(
    initialState = PotdViewState(),
) {
    private var countdownJob: Job? = null
    private var voteStatusJob: Job? = null
    private var participantsObserverJob: Job? = null

    init {
        observeAvailableParticipants()
        resolveHostStatus()
        observePotdState()
    }

    private fun observeAvailableParticipants() {
        participantsObserverJob?.cancel()
        participantsObserverJob =
            viewModelScope.launch {
                PlayerDirectory.observeCurrentClubPlayers().collect { players ->
                    updateState {
                        val normalizedAvailable = players.distinct()
                        val shouldPruneSelection = !isVotingActive
                        val normalizedSelected =
                            if (shouldPruneSelection) {
                                selectedParticipants
                                    .filter { it in normalizedAvailable }
                                    .distinct()
                            } else {
                                selectedParticipants
                            }

                        val hadNoParticipantsBefore = availableParticipants.isEmpty()
                        val nextSelectedParticipants =
                            if (!isVotingActive && hadNoParticipantsBefore && normalizedSelected.isEmpty() && normalizedAvailable.isNotEmpty()) {
                                normalizedAvailable
                            } else {
                                normalizedSelected
                            }

                        val nextCandidates = nextSelectedParticipants.filterNot { it == currentPlayerName }

                        copy(
                            availableParticipants = normalizedAvailable,
                            selectedParticipants = nextSelectedParticipants,
                            voteCandidates = nextCandidates,
                            selectedCandidate = selectedCandidate?.takeIf { it in nextCandidates },
                        )
                    }
                }
            }
    }

    override fun onEvent(event: PotdEvent) {
        when (event) {
            PotdEvent.StartPotdAsHost -> startPotdAsHost()
            PotdEvent.EndPotdAsHost -> endPotdAsHost()
            is PotdEvent.ToggleParticipantSelection -> toggleParticipantSelection(event.playerName)
            PotdEvent.SelectAllParticipants -> selectAllParticipants()
            PotdEvent.ClearParticipantSelection -> clearParticipantSelection()
            is PotdEvent.SelectEndOption -> {
                if (state.canEditParticipants) updateState { copy(endOption = event.option) }
            }
            PotdEvent.ResetEndOption -> updateState { copy(endOption = VotingEndOption.AFTER_FIVE_MINUTES) }
            is PotdEvent.SelectCandidate -> selectCandidate(event.playerName)
            PotdEvent.SubmitVote -> submitVote()
            PotdEvent.ConsumeActionState -> consumeActionState()
        }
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

    private fun selectCandidate(playerName: String) {
        if (!state.isVotingActive || !state.isCurrentUserSelectedParticipant || state.hasUserVoted) return
        if (playerName !in state.voteCandidates) return
        updateState { copy(selectedCandidate = playerName) }
    }

    private fun resolveHostStatus() {
        viewModelScope.launch {
            val sessionResult = restoreSessionUseCase()
            val hostResult = isCurrentUserHostPotdUseCase()
            val session = sessionResult.getOrNull()
            hostResult
                .onSuccess { isHost ->
                    updateState {
                        copy(
                            currentPlayerName = session?.playerName.orEmpty(),
                            isCurrentUserHost = isHost,
                            isHostStatusResolved = true,
                        )
                    }
                }
                .onFailure {
                    updateState {
                        copy(
                            currentPlayerName = session?.playerName.orEmpty(),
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
                actionState = PotdActionState.Idle,
                lastErrorMessage = null,
            )
        }
    }

    private fun startPotdAsHost() {
        viewModelScope.launch {
            if (!state.isHostStatusResolved) {
                updateFailureState(PotdAction.START_POTD, IllegalStateException("Host-Status wird noch geladen."))
                return@launch
            }

            if (!state.isCurrentUserHost) {
                updateFailureState(PotdAction.START_POTD, IllegalStateException("Nur der Host darf starten."))
                return@launch
            }

            if (state.selectedParticipants.size < 2) {
                updateFailureState(
                    PotdAction.START_POTD,
                    IllegalStateException("Bitte wähle mindestens zwei Teilnehmer aus."),
                )
                return@launch
            }

            setLoading(PotdAction.START_POTD)
            val result = startPotdAsHostUseCase(
                durationMs = state.endOption.durationMs,
                selectedParticipants = state.selectedParticipants,
            )
            handleResult(PotdAction.START_POTD, result)
        }
    }

    private fun submitVote() {
        viewModelScope.launch {
            if (!state.isVoteStatusResolved) {
                updateFailureState(PotdAction.SUBMIT_VOTE, IllegalStateException("Vote-Status wird noch geladen."))
                return@launch
            }

            if (!state.isCurrentUserSelectedParticipant) {
                updateFailureState(PotdAction.SUBMIT_VOTE, IllegalStateException("Du bist nicht freigeschaltet."))
                return@launch
            }

            if (state.hasUserVoted) {
                updateFailureState(PotdAction.SUBMIT_VOTE, IllegalStateException("Du hast bereits abgestimmt."))
                return@launch
            }

            val selectedCandidate = state.selectedCandidate
            if (selectedCandidate == null) {
                updateFailureState(PotdAction.SUBMIT_VOTE, IllegalStateException("Bitte wähle einen Spieler aus."))
                return@launch
            }

            setLoading(PotdAction.SUBMIT_VOTE)
            val result = submitPotdVoteUseCase(selectedCandidate)
            handleResult(PotdAction.SUBMIT_VOTE, result) {
                updateState { copy(hasUserVoted = true, isVoteStatusResolved = true) }
            }
        }
    }

    private fun endPotdAsHost() {
        viewModelScope.launch {
            if (!state.isCurrentUserHost) {
                updateFailureState(PotdAction.END_POTD, IllegalStateException("Nur der Host darf beenden."))
                return@launch
            }

            setLoading(PotdAction.END_POTD)
            val result = endPotdAsHostUseCase()
            handleResult(PotdAction.END_POTD, result)
        }
    }

    private fun observePotdState() {
        viewModelScope.launch {
            observePotdStateUseCase().collect { result ->
                result
                    .onSuccess { session ->
                        if (isVotingSessionActive(session.isActive, session.endTimeMs, Clock.System.now().toEpochMilliseconds())) {
                            val candidates =
                                session.selectedParticipants
                                    .filterNot { it == state.currentPlayerName }

                            updateState {
                                copy(
                                    selectedParticipants = session.selectedParticipants,
                                    voteCandidates = candidates,
                                    selectedCandidate = null,
                                    isVotingActive = true,
                                    currentPotdId = session.potdId,
                                    creatorPlayerName = session.creatorPlayerName,
                                    potdEndTimeMs = session.endTimeMs,
                                    hasUserVoted = false,
                                    isVoteStatusResolved = false,
                                    actionState = PotdActionState.Success(PotdAction.OBSERVE_POTD),
                                    lastErrorMessage = null,
                                )
                            }
                            resolveHasUserVoted()
                            if (session.endTimeMs > 0) {
                                startLocalCountdown(session.endTimeMs)
                            } else {
                                countdownJob?.cancel()
                                updateState { copy(timeLeftSeconds = 0) }
                            }
                        } else {
                            updateState {
                                copy(
                                    selectedParticipants = session.selectedParticipants,
                                    voteCandidates = session.selectedParticipants.filterNot { it == currentPlayerName },
                                    selectedCandidate = null,
                                    isVotingActive = false,
                                    currentPotdId = session.potdId,
                                    creatorPlayerName = session.creatorPlayerName,
                                    potdEndTimeMs = 0L,
                                    hasUserVoted = false,
                                    isVoteStatusResolved = true,
                                    timeLeftSeconds = 0,
                                    actionState = PotdActionState.Success(PotdAction.OBSERVE_POTD),
                                    lastErrorMessage = null,
                                )
                            }
                            voteStatusJob?.cancel()
                            countdownJob?.cancel()
                        }
                    }
                    .onFailure { throwable ->
                        updateFailureState(PotdAction.OBSERVE_POTD, throwable)
                    }
            }
        }
    }

    private fun resolveHasUserVoted() {
        voteStatusJob?.cancel()

        voteStatusJob =
            viewModelScope.launch {
                val result = hasUserVotedPotdUseCase()
                result
                    .onSuccess { hasVoted ->
                        updateState {
                            copy(
                                hasUserVoted = hasVoted,
                                isVoteStatusResolved = true,
                            )
                        }
                    }
                    .onFailure {
                        updateState {
                            copy(
                                hasUserVoted = true,
                                isVoteStatusResolved = true,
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
                        updateState { copy(timeLeftSeconds = (remainingMs / 1000).toInt()) }
                        delay(1000.milliseconds)
                    } else {
                        updateState { copy(timeLeftSeconds = 0, isVotingActive = false) }
                        break
                    }
                }
            }
    }

    private fun setLoading(action: PotdAction) {
        updateState {
            copy(
                actionState = PotdActionState.Loading(action),
                lastErrorMessage = null,
            )
        }
    }

    private fun <T> handleResult(
        action: PotdAction,
        result: Result<T>,
        onSuccess: (T) -> Unit = {},
    ) {
        result
            .onSuccess { value ->
                when (action) {
                    PotdAction.START_POTD -> AnalyticsManager.logEvent(PotdAnalyticsEvent.ROUND_STARTED)
                    PotdAction.SUBMIT_VOTE -> AnalyticsManager.logEvent(PotdAnalyticsEvent.VOTE_SUCCEEDED)
                    else -> Unit
                }
                onSuccess(value)
                updateState {
                    copy(
                        actionState = PotdActionState.Success(action),
                        lastErrorMessage = null,
                    )
                }
            }
            .onFailure { throwable ->
                updateFailureState(action, throwable)
            }
    }

    private fun updateFailureState(
        action: PotdAction,
        throwable: Throwable,
    ) {
        val message = throwable.message ?: "Unbekannter Fehler"
        updateState {
            copy(
                actionState = PotdActionState.Failure(action, message),
                lastErrorMessage = message,
            )
        }
    }
}
