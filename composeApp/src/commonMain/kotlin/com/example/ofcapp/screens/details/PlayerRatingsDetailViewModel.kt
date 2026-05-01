package com.example.ofcapp.screens.details

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.firebase.FirestorePollRepository
import com.example.ofcapp.firebase.LoadPlayerRatingsUseCase
import com.example.ofcapp.firebase.PlayerRatingEntry
import com.example.ofcapp.firebase.PollRepository
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class PlayerRatingsDetailViewModel(
    private val playerName: String,
    private val repository: PollRepository = FirestorePollRepository(),
    private val loadPlayerRatingsUseCase: LoadPlayerRatingsUseCase = LoadPlayerRatingsUseCase(repository),
    initialState: PlayerRatingsDetailViewState = PlayerRatingsDetailViewState.empty(playerName)
) : BaseViewModel<PlayerRatingsDetailViewState, PlayerRatingsDetailScreenEvent>(
    initialState = initialState
) {

    init {
        loadPlayerRatings()
    }

    override fun onEvent(event: PlayerRatingsDetailScreenEvent) {
        when (event) {
            PlayerRatingsDetailScreenEvent.RefreshRatingsScreen -> loadPlayerRatings()
            PlayerRatingsDetailScreenEvent.ConsumeErrorMessage -> {
                updateState { copy(errorMessage = null) }
            }
        }
    }

    private fun loadPlayerRatings() {
        updateState {
            copy(
                playerName = playerName,
                isLoading = true,
                errorMessage = null
            )
        }

        viewModelScope.launch {
            val result = loadPlayerRatingsUseCase(playerName)
            result
                .onSuccess { entries ->
                    val averageRating = if (entries.isEmpty()) 0.0 else entries.map { it.rating }.average()
                    updateState {
                        copy(
                            playerName = playerName,
                            playerEntries = entries,
                            ratingCount = entries.size,
                            averageLabel = formatAverageLabel(averageRating),
                            trend = calculateTrend(entries, averageRating),
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { throwable ->
                    updateState {
                        copy(
                            playerName = playerName,
                            isLoading = false,
                            errorMessage = throwable.message ?: "Spielerbewertungen konnten nicht geladen werden."
                        )
                    }
                }
        }
    }

    private fun formatAverageLabel(averageRating: Double): String {
        return ((averageRating * 10.0).roundToInt() / 10.0).toString()
    }

    private fun calculateTrend(
        playerEntries: List<PlayerRatingEntry>,
        overallAverage: Double
    ): PlayerTrendDirection? {
        if (playerEntries.size < 2) return null

        val last5Average = playerEntries.take(5).map { it.rating }.average()

        return when {
            last5Average > overallAverage + 0.1 -> PlayerTrendDirection.UP
            last5Average < overallAverage - 0.1 -> PlayerTrendDirection.DOWN
            else -> PlayerTrendDirection.FLAT
        }
    }
}


