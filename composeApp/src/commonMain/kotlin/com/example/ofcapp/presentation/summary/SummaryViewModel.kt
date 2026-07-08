package com.example.ofcapp.presentation.summary

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.domain.usecase.poll.LoadCurrentPollSummaryUseCase
import com.example.ofcapp.domain.usecase.potd.LoadCurrentPotdWinnerUseCase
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
                }
                .onFailure { throwable ->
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

    // --- LAYOUT HELPERS ---

    /**
     * Bestimmt die Anzahl der Spalten für das responsive Layout basierend auf verfügbarer Breite.
     * - >= 1080.dp: 3 Spalten (Desktop)
     * - >= 720.dp: 2 Spalten (Tablet)
     * - < 720.dp: 1 Spalte (Mobile)
     */
    internal fun calculateDesktopColumnCount(availableWidth: Dp): Int = when {
        availableWidth >= 1080.dp -> 3
        availableWidth >= 720.dp -> 2
        else -> 1
    }

    /**
     * Prüft, ob ein Spieler der aktuelle Benutzer ist (Case-Insensitive Vergleich).
     */
    internal fun isCurrentPlayer(
        playerName: String,
        currentPlayerName: String,
    ): Boolean = playerName.equals(currentPlayerName, ignoreCase = true)
}
