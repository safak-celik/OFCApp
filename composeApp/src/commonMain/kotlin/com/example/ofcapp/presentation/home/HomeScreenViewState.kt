package com.example.ofcapp.presentation.home

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.presentation.summary.details.PlayerRatingEntryUi

data class HomePlayerStatsUi(val goals: Int, val assists: Int, val passSuccessRate: Int)

data class HomeViewState(
    val playerName: String,
    val isHostUser: Boolean,
    val playerStats: HomePlayerStatsUi?,
    val chartEntries: List<PlayerRatingEntryUi>,
    val isLoading: Boolean,
    val errorMessage: String?,
) : BaseViewState {
    companion object {
        fun empty(playerName: String = ""): HomeViewState = HomeViewState(
            playerName = playerName,
            playerStats = null,
            isHostUser = false,
            chartEntries = emptyList(),
            isLoading = true,
            errorMessage = null,
        )
    }
}
