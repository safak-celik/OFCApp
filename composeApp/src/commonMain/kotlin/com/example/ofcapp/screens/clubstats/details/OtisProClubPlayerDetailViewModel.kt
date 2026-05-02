package com.example.ofcapp.screens.clubstats.details

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.screens.clubstats.EaOtisProClubStatsRepository
import com.example.ofcapp.screens.clubstats.OtisProClubStatsRepository
import kotlinx.coroutines.launch

class OtisProClubPlayerDetailViewModel(
    private val playerName: String,
    private val repository: OtisProClubStatsRepository = EaOtisProClubStatsRepository(),
    initialState: OtisProClubPlayerDetailViewState = OtisProClubPlayerDetailViewState.empty(playerName)
) : BaseViewModel<OtisProClubPlayerDetailViewState, OtisProClubPlayerDetailScreenEvent>(initialState = initialState) {

    init {
        loadPlayerStats()
    }

    override fun onEvent(event: OtisProClubPlayerDetailScreenEvent) {
        when (event) {
            OtisProClubPlayerDetailScreenEvent.Refresh -> loadPlayerStats()
            OtisProClubPlayerDetailScreenEvent.ConsumeErrorMessage -> updateState { copy(errorMessage = null) }
        }
    }

    private fun loadPlayerStats() {
        updateState { copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            repository.loadPlayerStats(playerName)
                .onSuccess { stats ->
                    updateState {
                        copy(
                            playerStats = stats,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { throwable ->
                    updateState {
                        copy(
                            playerStats = null,
                            isLoading = false,
                            errorMessage = throwable.message
                                ?: "Spielerstatistiken konnten nicht geladen werden."
                        )
                    }
                }
        }
    }
}

