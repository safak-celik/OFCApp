package com.example.ofcapp.screens.clubstats

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import kotlinx.coroutines.launch

class OtisProClubStatsViewModel(
    private val repository: OtisProClubStatsRepository = EaOtisProClubStatsRepository(),
    initialState: OtisProClubStatsViewState = OtisProClubStatsViewState.empty()
) : BaseViewModel<OtisProClubStatsViewState, OtisProClubStatsEvent>(initialState = initialState) {

    init {
        loadStats()
    }

    override fun onEvent(event: OtisProClubStatsEvent) {
        when (event) {
            OtisProClubStatsEvent.Refresh -> loadStats()
            OtisProClubStatsEvent.ConsumeErrorMessage -> updateState { copy(errorMessage = null) }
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

