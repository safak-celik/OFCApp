package com.example.ofcapp.firebase

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Clock

class PollViewModel(
    private val repository: PollRepository = FirestorePollRepository(),
    private val startPollAsHostUseCase: StartPollAsHostUseCase = StartPollAsHostUseCase(repository),
    private val submitRatingsUseCase: SubmitRatingsUseCase = SubmitRatingsUseCase(repository),
    private val observePollStateUseCase: ObservePollStateUseCase = ObservePollStateUseCase(repository),
    private val endPollUseCase: EndPollUseCase = EndPollUseCase(repository),
    private val resetAllRatingsAsHostUseCase: ResetAllRatingsAsHostUseCase = ResetAllRatingsAsHostUseCase(repository),
    private val hasUserVotedUseCase: HasUserVotedUseCase = HasUserVotedUseCase(repository),
    private val isCurrentUserHostUseCase: IsCurrentUserHostUseCase = IsCurrentUserHostUseCase(repository),
    private val loadCurrentPollSummaryUseCase: LoadCurrentPollSummaryUseCase = LoadCurrentPollSummaryUseCase(repository),
    private val loadPlayerRatingsUseCase: LoadPlayerRatingsUseCase = LoadPlayerRatingsUseCase(repository)
) : BaseViewModel<PollViewState, PollEvent>(
    initialState = PollViewState()
) {
    private var countdownJob: Job? = null
    private var voteStatusJob: Job? = null

    init {
        resolveHostStatus()
        observePollState()
    }

    // Hier landen alle Events, die aus der UI (Compose) abgefeuert werden
    override fun onEvent(event: PollEvent) {
        when (event) {
            PollEvent.StartPollAsHost -> startPollAsHost()
            PollEvent.EndPollAsHost -> endPollAsHost()
            PollEvent.ResetAllRatingsAsHost -> resetAllRatingsAsHost()
            is PollEvent.SubmitRatings -> submitRatings(event.ratings)
            PollEvent.LoadSummary -> loadSummary()
            is PollEvent.LoadPlayerRatings -> loadPlayerRatings(event.playerName)
            PollEvent.ConsumeActionState -> consumeActionState()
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
                            isHostStatusResolved = true
                        )
                    }
                }
                .onFailure {
                    updateState {
                        copy(
                            isCurrentUserHost = false,
                            isHostStatusResolved = true
                        )
                    }
                }
        }
    }

    private fun consumeActionState() {
        updateState {
            copy(
                actionState = PollActionState.Idle,
                lastErrorMessage = null
            )
        }
    }

    private fun startPollAsHost() {
        viewModelScope.launch {
            if (!state.isHostStatusResolved) {
                updateFailureState(
                    PollAction.START_POLL,
                    IllegalStateException("Host-Status wird noch geladen. Bitte kurz warten.")
                )
                return@launch
            }

            if (!state.isCurrentUserHost) {
                updateFailureState(
                    PollAction.START_POLL,
                    IllegalStateException("Nur der Host darf eine neue Runde starten.")
                )
                return@launch
            }

            setLoading(PollAction.START_POLL)

            val result = startPollAsHostUseCase()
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
                    IllegalStateException("Nur der Host darf die Umfrage beenden.")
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
                    IllegalStateException("Nur der Host darf alle Bewertungen loeschen.")
                )
                return@launch
            }

            setLoading(PollAction.RESET_RATINGS)
            val result = resetAllRatingsAsHostUseCase()
            handleResult(PollAction.RESET_RATINGS, result) {
                updateState {
                    copy(
                        summaryEntries = emptyList(),
                        hasUserVoted = false,
                        isVoteStatusResolved = true,
                        timeLeftSeconds = 0
                    )
                }
            }
        }
    }

    private fun submitRatings(ratingsMap: Map<String, Int>) {
        viewModelScope.launch {
            if (!state.isVoteStatusResolved) {
                updateFailureState(
                    PollAction.SUBMIT_RATINGS,
                    IllegalStateException("Vote-Status wird noch geladen. Bitte kurz warten.")
                )
                return@launch
            }

            if (state.isVotingActive && state.hasUserVoted) {
                updateFailureState(
                    PollAction.SUBMIT_RATINGS,
                    IllegalStateException("Du hast bereits abgestimmt. Bitte warte bis der Timer abgelaufen ist.")
                )
                return@launch
            }

            setLoading(PollAction.SUBMIT_RATINGS)

            val result = submitRatingsUseCase(ratingsMap)
            handleResult(action = PollAction.SUBMIT_RATINGS, result = result) {
                updateState { copy(hasUserVoted = true, isVoteStatusResolved = true) }
            }
        }
    }

    private fun loadSummary() {
        viewModelScope.launch {
            setLoading(PollAction.LOAD_SUMMARY)

            val result = loadCurrentPollSummaryUseCase()
            handleResult(PollAction.LOAD_SUMMARY, result) { summaryEntries ->
                updateState { copy(summaryEntries = summaryEntries) }
            }
        }
    }

    private fun loadPlayerRatings(playerName: String) {
        viewModelScope.launch {
            updateState { copy(playerRatingEntries = emptyList()) }
            setLoading(PollAction.LOAD_PLAYER_RATINGS)

            val result = loadPlayerRatingsUseCase(playerName)
            handleResult(PollAction.LOAD_PLAYER_RATINGS, result) { playerRatingEntries ->
                updateState { copy(playerRatingEntries = playerRatingEntries) }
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
                                    isVotingActive = true,
                                    currentPollId = pollSession.pollId,
                                    hasUserVoted = false,
                                    isVoteStatusResolved = false,
                                    summaryEntries = if (isNewRound) emptyList() else summaryEntries,
                                    actionState = PollActionState.Success(PollAction.OBSERVE_POLL),
                                    lastErrorMessage = null
                                )
                            }
                            // Parallel: Vote-Status auflösen
                            resolveHasUserVoted()
                            startLocalCountdown(pollSession.endTimeMs)
                        } else {
                            updateState {
                                copy(
                                    isVotingActive = false,
                                    currentPollId = pollSession.pollId,
                                    hasUserVoted = false,
                                    isVoteStatusResolved = true,
                                    timeLeftSeconds = 0,
                                    actionState = PollActionState.Success(PollAction.OBSERVE_POLL),
                                    lastErrorMessage = null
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

        voteStatusJob = viewModelScope.launch {
            val result = hasUserVotedUseCase()
            result
                .onSuccess { hasVoted ->
                    updateState {
                        copy(
                            hasUserVoted = hasVoted,
                            isVoteStatusResolved = true
                        )
                    }
                }
                .onFailure {
                    updateState {
                        copy(
                            hasUserVoted = true,
                            isVoteStatusResolved = true
                        )
                    }
                }
        }
    }

    private fun startLocalCountdown(endTimeMs: Long) {
        countdownJob?.cancel()

        countdownJob = viewModelScope.launch {
            while (true) {
                val nowMs = Clock.System.now().toEpochMilliseconds()
                val remainingMs = endTimeMs - nowMs

                if (remainingMs > 0) {
                    updateState { copy(timeLeftSeconds = (remainingMs / 1000).toInt()) }
                    delay(1000)
                } else {
                    updateState { copy(timeLeftSeconds = 0) }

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
                lastErrorMessage = null
            )
        }
    }

    private fun <T> handleResult(
        action: PollAction,
        result: Result<T>,
        onSuccess: (T) -> Unit = {}
    ) {
        result
            .onSuccess { value ->
                onSuccess(value)
                updateState {
                    copy(
                        actionState = PollActionState.Success(action),
                        lastErrorMessage = null
                    )
                }
            }
            .onFailure { throwable ->
                updateFailureState(action, throwable)
            }
    }

    private fun updateFailureState(action: PollAction, throwable: Throwable) {
        val message = throwable.message ?: "Unbekannter Fehler"
        println("Fehler bei $action: $message")

        updateState {
            copy(
                actionState = PollActionState.Failure(action, message),
                lastErrorMessage = message
            )
        }
    }
}