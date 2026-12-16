package com.example.clubsrating.feature.clubstats.presentation

import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType
import com.example.clubsrating.feature.clubstats.presentation.components.RecentMatchStatsChartState
import com.example.clubsrating.presentation.summary.details.PlayerTrendDirection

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
    val error: AppError?,
    val selectedTopPerformerMatchStats: TopPerformerMatchStatsDialogUi? = null,
) : BaseViewState {
    val screenError: ScreenError?
        get() = clubScreenError(error, stats)

    companion object {
        fun empty(): ClubStatsViewState = ClubStatsViewState(
            stats = null,
            isLoading = false,
            isLoadingResults = false,
            selectedMatchType = ProClubMatchType.LEAGUE,
            selectedTopPerformerFilter = ClubTopPerformerFilter.SCORER,
            selectedLineupPlayerStats = null,
            error = null,
        )
    }
}
