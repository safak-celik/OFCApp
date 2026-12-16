package com.example.clubsrating.feature.clubstats.presentation.details

import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.domain.repository.SavedLineup
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType
import com.example.clubsrating.feature.clubstats.presentation.ClubTopPerformerFilter
import com.example.clubsrating.feature.clubstats.presentation.TopPerformerMatchStatsDialogUi
import com.example.clubsrating.feature.clubstats.presentation.clubScreenError

data class ClubDetailsViewState(
    val stats: ClubStats? = null,
    val isLoading: Boolean = false,
    val isLoadingLineup: Boolean = false,
    val isLoadingResults: Boolean = false,
    val selectedMatchType: ProClubMatchType = ProClubMatchType.LEAGUE,
    val selectedFilter: ClubTopPerformerFilter = ClubTopPerformerFilter.SCORER,
    val error: AppError? = null,
    val publicLineup: SavedLineup? = null,
    val lineupError: AppError? = null,
    val selectedTopPerformerMatchStats: TopPerformerMatchStatsDialogUi? = null,
) : BaseViewState {
    val screenError: ScreenError?
        get() = clubScreenError(error, stats)
}
