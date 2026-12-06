package com.example.ofcapp.presentation.home

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.feature.clubstats.presentation.components.RecentMatchStatsChartState
import com.example.ofcapp.presentation.summary.details.PlayerRatingEntryUi

data class HomePlayerStatsUi(val goals: Int, val assists: Int, val passSuccessRate: Int, val tackleSuccessRate: Int? = null)

internal data class HomeVotingUiState(
    val currentPollId: String? = null,
    val isPollVotingActive: Boolean = false,
    val hasUserVotedInPoll: Boolean = false,
    val isPotdVotingActive: Boolean = false,
)

data class HomeViewState(
    val playerName: String,
    val isHostUser: Boolean,
    val playerStats: HomePlayerStatsUi?,
    val chartEntries: List<PlayerRatingEntryUi>,
    val isLoading: Boolean,
    val errorMessage: String?,
    val recentMatchStats: RecentMatchStatsChartState = RecentMatchStatsChartState(),
    val isRefreshing: Boolean = false,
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
