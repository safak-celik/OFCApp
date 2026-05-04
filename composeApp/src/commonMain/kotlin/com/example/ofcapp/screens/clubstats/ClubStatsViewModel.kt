package com.example.ofcapp.screens.clubstats

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import kotlinx.coroutines.launch

class ClubStatsViewModel(
    private val repository: OtisProClubStatsRepository,
    initialState: ClubStatsViewState = ClubStatsViewState.empty()
) : BaseViewModel<ClubStatsViewState, ClubStatsEvent>(initialState = initialState) {

    init {
        loadStats()
    }

    override fun onEvent(event: ClubStatsEvent) {
        when (event) {
            ClubStatsEvent.Refresh -> loadStats()
            ClubStatsEvent.ConsumeErrorMessage -> updateState { copy(errorMessage = null) }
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
                            errorMessage = null
                        )
                    }
                }
                .onFailure { throwable ->
                    updateState {
                        copy(
                            stats = null,
                            isLoading = false,
                            errorMessage = throwable.message ?: "Otis-Pro-Club-Statistiken konnten nicht geladen werden."
                        )
                    }
                }
        }
    }
}
