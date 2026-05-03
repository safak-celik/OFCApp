package com.example.ofcapp.screens.details

import com.example.ofcapp.base.BaseViewState
enum class PlayerTrendDirection {
    UP, FLAT, DOWN
}

data class PlayerRatingEntryUi(
    val createdAtLabel: String,
    val ratingLabel: String,
    val showDividerBelow: Boolean,
)

data class PlayerRatingsMonthGroupUi(
    val monthKey: String,
    val monthLabel: String,
    val averageLabel: String,
    val count: Int,
    val isExpanded: Boolean,
    val entries: List<PlayerRatingEntryUi>,
    val sortOrder: Int,
)

data class PlayerRatingsDetailViewState(
    val playerName: String,
    val ratingCount: Int,
    val averageLabel: String,
    val trend: PlayerTrendDirection?,
    val monthGroups: List<PlayerRatingsMonthGroupUi>,
    val isLoading: Boolean,
    val errorMessage: String?
) : BaseViewState {
    companion object {
        fun empty(playerName: String = ""): PlayerRatingsDetailViewState {
            return PlayerRatingsDetailViewState(
                playerName = playerName,
                ratingCount = 0,
                averageLabel = "0.0",
                trend = null,
                monthGroups = emptyList(),
                isLoading = false,
                errorMessage = null
            )
        }
    }
}


