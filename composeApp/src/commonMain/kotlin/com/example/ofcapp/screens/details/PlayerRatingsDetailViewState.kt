package com.example.ofcapp.screens.details

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.firebase.PlayerRatingEntry

enum class PlayerTrendDirection {
    UP, FLAT, DOWN
}

data class PlayerRatingsDetailViewState(
    val playerName: String,
    val playerEntries: List<PlayerRatingEntry>,
    val ratingCount: Int,
    val averageLabel: String,
    val trend: PlayerTrendDirection?,
    val isLoading: Boolean,
    val errorMessage: String?
) : BaseViewState {
    companion object {
        fun empty(playerName: String = ""): PlayerRatingsDetailViewState {
            return PlayerRatingsDetailViewState(
                playerName = playerName,
                playerEntries = emptyList(),
                ratingCount = 0,
                averageLabel = "0.0",
                trend = null,
                isLoading = false,
                errorMessage = null
            )
        }
    }
}


