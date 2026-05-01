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
    private val hasUserVotedUseCase: HasUserVotedUseCase = HasUserVotedUseCase(repository)
) : BaseViewModel<PollViewState, PollEvent>(
    initialState = PollViewState()
) {
    private var countdownJob: Job? = null
    private var voteStatusJob: Job? = null

    init {
        observePollState()
    }

    // Hier landen alle Events, die aus der UI (Compose) abgefeuert werden
    override fun onEvent(event: PollEvent) {
        when (event) {
            is PollEvent.StartPollAsHost -> startPollAsHost()
            is PollEvent.SubmitRatings -> submitRatings(event.ratings)
            PollEvent.ConsumeActionState -> consumeActionState()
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
            setLoading(PollAction.START_POLL)

            val result = startPollAsHostUseCase()
            handleResult(action = PollAction.START_POLL, result = result) { endTimeMs ->
                println("Umfrage erfolgreich gestartet bis: $endTimeMs")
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

    private fun observePollState() {
        viewModelScope.launch {
            observePollStateUseCase().collect { result ->
                result
                    .onSuccess { pollSession ->
                        if (pollSession.isActive) {
                            updateState {
                                copy(
                                    isVotingActive = true,
                                    isVoteStatusResolved = false,
                                    actionState = PollActionState.Success(PollAction.OBSERVE_POLL),
                                    lastErrorMessage = null
                                )
                            }
                            resolveHasUserVoted()
                            startLocalCountdown(pollSession.endTimeMs)
                        } else {
                            updateState {
                                copy(
                                    isVotingActive = false,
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
                    // Bei Fehler konservativ blockieren, um Doppel-Votes nach Restart zu verhindern.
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
                    val result = endPollUseCase()
                    handleResult(PollAction.END_POLL, result)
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