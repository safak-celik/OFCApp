package com.example.ofcapp.screens.clubstats

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import kotlinx.coroutines.launch

class ClubStatsViewModel(private val repository: ClubStatsRepository, initialState: ClubStatsViewState = ClubStatsViewState.empty()) :
    BaseViewModel<ClubStatsViewState, ClubStatsEvent>(initialState = initialState) {
    init {
        loadStats()
    }

    override fun onEvent(event: ClubStatsEvent) {
        when (event) {
            ClubStatsEvent.Refresh -> loadStats()
            ClubStatsEvent.ConsumeErrorMessage -> updateState { copy(errorMessage = null) }
            is ClubStatsEvent.ChangeMatchType -> {
                updateState { copy(selectedMatchType = event.matchType) }
                loadRecentResults(event.matchType)
            }
        }
    }

    private fun loadRecentResults(matchType: ProClubMatchType) {
        updateState { copy(isLoadingResults = true) }
        viewModelScope.launch {
            repository.loadRecentResults(matchType)
                .onSuccess { results ->
                    updateState {
                        copy(
                            stats = stats?.copy(recentResults = results),
                            isLoadingResults = false,
                        )
                    }
                }
                .onFailure {
                    updateState { copy(isLoadingResults = false) }
                }
        }
    }

    private fun loadStats() {
        updateState { copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            repository.loadStats()
                .onSuccess { stats ->
                    updateState {
                        copy(
                            stats = stats,
                            isLoading = false,
                            errorMessage = null,
                        )
                    }
                }
                .onFailure { throwable ->
                    updateState {
                        copy(
                            stats = null,
                            isLoading = false,
                            errorMessage = throwable.message ?: "Otis-Pro-Club-Statistiken konnten nicht geladen werden.",
                        )
                    }
                }
        }
    }
}
