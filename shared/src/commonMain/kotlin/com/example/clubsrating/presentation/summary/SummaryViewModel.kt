package com.example.clubsrating.presentation.summary

import androidx.lifecycle.viewModelScope
import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.feature.poll.domain.usecase.poll.LoadCurrentPollSummaryUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.LoadCurrentPotdWinnerUseCase
import kotlinx.coroutines.async
import kotlinx.coroutines.launch

class SummaryViewModel(
    private val loadCurrentPollSummaryUseCase: LoadCurrentPollSummaryUseCase,
    private val loadCurrentPotdWinnerUseCase: LoadCurrentPotdWinnerUseCase,
    initialState: SummaryViewState = SummaryViewState.empty(),
) : BaseViewModel<SummaryViewState, SummaryScreenEvent>(initialState = initialState) {
    init {
        loadSummary()
    }

    override fun onEvent(event: SummaryScreenEvent) {
        when (event) {
            SummaryScreenEvent.RefreshSummaryScreen -> loadSummary()
            SummaryScreenEvent.ConsumeErrorMessage -> updateState { copy(errorMessage = null) }
        }
    }

    private fun loadSummary() {
        updateState { copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            // Beide Requests PARALLEL ausführen statt sequenziell
            val summaryDeferred = async { loadCurrentPollSummaryUseCase() }
            val potdDeferred = async { loadCurrentPotdWinnerUseCase() }

            val summaryResult = summaryDeferred.await()
            val potdResult = potdDeferred.await()

            summaryResult
                .onSuccess { summaryEntries ->
                    val winner = potdResult.getOrNull()
                    updateState {
                        copy(
                            summaryEntries = summaryEntries,
                            currentPotdWinner = winner,
                            isLoading = false,
                            errorMessage = null,
                        )
                    }
                }.onFailure { throwable ->
                    val winner = potdResult.getOrNull()
                    updateState {
                        copy(
                            currentPotdWinner = winner,
                            isLoading = false,
                            errorMessage = throwable.message ?: "Auswertung konnte nicht geladen werden.",
                        )
                    }
                }
        }
    }
}
