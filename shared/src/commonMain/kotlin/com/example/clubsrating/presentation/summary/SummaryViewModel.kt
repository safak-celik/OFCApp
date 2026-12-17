package com.example.clubsrating.presentation.summary

import androidx.lifecycle.viewModelScope
import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.toAppError
import com.example.clubsrating.feature.poll.domain.model.PollResults
import com.example.clubsrating.feature.poll.domain.model.PollSession
import com.example.clubsrating.feature.poll.domain.policy.VoteStatusPolicy
import com.example.clubsrating.feature.poll.domain.usecase.poll.HasUserVotedUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.ObservePollResultsUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.ObservePollStateUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.ObserveCurrentPotdWinnerUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.seconds

/**
 * Shows the results live: the server publishes them a moment after a vote has ended, which is usually after the last
 * voter has already arrived on this screen. Until then, the state says what is being waited for.
 */
class SummaryViewModel(
    private val observePollResults: ObservePollResultsUseCase,
    private val observePollState: ObservePollStateUseCase,
    private val hasUserVoted: HasUserVotedUseCase,
    private val observeCurrentPotdWinner: ObserveCurrentPotdWinnerUseCase,
    initialState: SummaryViewState = SummaryViewState.empty(),
) : BaseViewModel<SummaryViewState, SummaryScreenEvent>(initialState = initialState) {
    private var observation: Job? = null
    private var publishedRoundIds: Set<String> = emptySet()

    /** The round this screen has seen running and whose result it is waiting for. */
    private var awaitedRoundId: String? = null

    init {
        observe()
        viewModelScope.launch { observeRound() }
    }

    override fun onEvent(event: SummaryScreenEvent) {
        when (event) {
            // Also reconnects a listener that has ended with an error.
            SummaryScreenEvent.RefreshSummaryScreen -> observe()
            SummaryScreenEvent.ConsumeResultArrived -> updateState { copy(hasResultArrived = false) }
        }
    }

    private fun observe() {
        observation?.cancel()
        updateState { copy(isLoading = true, error = null) }

        observation = viewModelScope.launch {
            launch {
                // The listener keeps waiting, so results that arrive later still replace the error.
                val timeout = launch {
                    delay(FIRST_RESULT_TIMEOUT)
                    updateState { copy(isLoading = false, error = AppError.TIMEOUT) }
                }
                observePollResults().collect { result ->
                    timeout.cancel()
                    result.fold(
                        onSuccess = ::showResults,
                        onFailure = { error -> updateState { copy(isLoading = false, error = error.toAppError()) } },
                    )
                }
            }
            launch {
                observeCurrentPotdWinner().collect { result ->
                    // The winner is an extra: if it cannot be loaded, the ratings are shown without it.
                    result.onSuccess { winner -> updateState { copy(currentPotdWinner = winner) } }
                }
            }
        }
    }

    private fun showResults(results: PollResults) {
        publishedRoundIds = results.roundIds
        val arrived = awaitedRoundId?.let { it in results.roundIds } == true
        if (arrived) awaitedRoundId = null
        // One update, so the status disappears in the same moment as the new numbers appear.
        updateState {
            copy(
                summaryEntries = results.summaries,
                isLoading = false,
                error = null,
                roundStatus = roundStatus.takeUnless { arrived },
                hasResultArrived = hasResultArrived || arrived,
            )
        }
    }

    // collectLatest: a new state of the round cancels whatever was being waited for in the previous one.
    private suspend fun observeRound() {
        observePollState().collectLatest { result ->
            val session = result.getOrNull() ?: return@collectLatest
            if (session.isActive) onRoundRunning(session) else onRoundOver(session)
        }
    }

    private suspend fun onRoundRunning(session: PollSession) {
        awaitedRoundId = null
        updateState { copy(roundStatus = null) }
        if (session.pollId.isBlank() || session.pollId in publishedRoundIds) return
        if (!VoteStatusPolicy.awaitAnswer { hasUserVoted() }) return
        awaitedRoundId = session.pollId
        updateState { copy(roundStatus = SummaryRoundStatus.WAITING_FOR_OTHERS) }
    }

    private suspend fun onRoundOver(session: PollSession) {
        // Only for a round this screen has seen running. An older round without a result is not going to get one.
        val roundId = awaitedRoundId?.takeIf { it == session.pollId && it !in publishedRoundIds }
        if (roundId == null) {
            awaitedRoundId = null
            updateState { copy(roundStatus = null) }
            return
        }
        updateState { copy(roundStatus = SummaryRoundStatus.CALCULATING) }
        delay(MAX_CALCULATING_TIME)
        // No result after all, for example because a host has reset the ratings.
        awaitedRoundId = null
        updateState { copy(roundStatus = null) }
    }

    private companion object {
        val FIRST_RESULT_TIMEOUT = 10.seconds
        val MAX_CALCULATING_TIME = 30.seconds
    }
}
