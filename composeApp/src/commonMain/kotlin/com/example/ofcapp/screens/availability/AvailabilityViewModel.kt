package com.example.ofcapp.screens.availability

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.usecases.AvailabilityVoteEntry
import com.example.ofcapp.usecases.HasUserVotedAvailabilityUseCase
import com.example.ofcapp.usecases.LoadCurrentUserAvailabilityVoteUseCase
import com.example.ofcapp.usecases.ObserveAvailabilityStateUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class AvailabilityViewModel(
    private val observeAvailabilityStateUseCase: ObserveAvailabilityStateUseCase,
    private val hasUserVotedAvailabilityUseCase: HasUserVotedAvailabilityUseCase,
    private val loadCurrentUserAvailabilityVoteUseCase: LoadCurrentUserAvailabilityVoteUseCase,
) : BaseViewModel<AvailabilityViewState, AvailabilityEvent>(
    initialState = AvailabilityViewState(),
) {
    private var voteStatusJob: Job? = null

    init {
        observeAvailabilityState()
    }

    override fun onEvent(event: AvailabilityEvent) {
        // Push-only mode: Die Availability-UI ist entfernt, deshalb werden keine UI-Events mehr verarbeitet.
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
