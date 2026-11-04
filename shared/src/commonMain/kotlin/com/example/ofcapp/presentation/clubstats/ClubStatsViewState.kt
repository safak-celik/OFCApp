package com.example.ofcapp.presentation.clubstats

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import com.example.ofcapp.presentation.summary.components.RecentMatchStatsChartState
import com.example.ofcapp.presentation.summary.details.PlayerTrendDirection

data class TopPerformerMatchStatsDialogUi(
    val playerName: String,
    val chartState: RecentMatchStatsChartState = RecentMatchStatsChartState(),
    val isLoading: Boolean = true,
)

data class LineupPlayerStatsDialogUi(
    val playerName: String,
    val averageRating: Double?,
    val trend: PlayerTrendDirection?,
    val goals: Int,
    val assists: Int,
    val passSuccessRate: Int,
    val isLoading: Boolean,
    val errorMessage: String?,
    val tackleSuccessRate: Int? = null,
)

data class ClubStatsViewState(
    val stats: ClubStats?,
    val isLoading: Boolean,
    val isLoadingResults: Boolean,
    val selectedMatchType: ProClubMatchType,
    val selectedTopPerformerFilter: ClubTopPerformerFilter,
    val selectedLineupPlayerStats: LineupPlayerStatsDialogUi?,
    val errorMessage: String?,
    val selectedTopPerformerMatchStats: TopPerformerMatchStatsDialogUi? = null,
) : BaseViewState {
    companion object {
        fun empty(): ClubStatsViewState = ClubStatsViewState(
            stats = null,
            isLoading = false,
            isLoadingResults = false,
            selectedMatchType = ProClubMatchType.LEAGUE,
            selectedTopPerformerFilter = ClubTopPerformerFilter.SCORER,
            selectedLineupPlayerStats = null,
            errorMessage = null,
        )
    }
}
