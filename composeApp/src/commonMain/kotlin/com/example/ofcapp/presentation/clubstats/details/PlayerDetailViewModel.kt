package com.example.ofcapp.presentation.clubstats.details

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.data.repository.clubstats.ClubStatsRepository
import kotlinx.coroutines.launch

class PlayerDetailViewModel(
    private val playerName: String,
    private val repository: ClubStatsRepository,
    initialState: PlayerDetailViewState = PlayerDetailViewState.empty(playerName),
) : BaseViewModel<PlayerDetailViewState, PlayerDetailScreenEvent>(initialState = initialState) {
    init {
        loadPlayerStats()
    }

    override fun onEvent(event: PlayerDetailScreenEvent) {
        when (event) {
            PlayerDetailScreenEvent.Refresh -> loadPlayerStats()
            PlayerDetailScreenEvent.ConsumeErrorMessage -> updateState { copy(errorMessage = null) }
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
                            errorMessage = null,
                        )
                    }
                }
                .onFailure { throwable ->
                    updateState {
                        copy(
                            playerStats = null,
                            isLoading = false,
                            errorMessage =
                            throwable.message
                                ?: "Spielerstatistiken konnten nicht geladen werden.",
                        )
                    }
                }
        }
    }
}
