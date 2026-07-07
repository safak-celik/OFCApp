package com.example.ofcapp.presentation.clubstats

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType

data class ClubStatsViewState(
    val stats: ClubStats?,
    val isLoading: Boolean,
    val isLoadingResults: Boolean,
    val selectedMatchType: ProClubMatchType,
    val selectedTopPerformerFilter: ClubTopPerformerFilter,
    val errorMessage: String?,
) : BaseViewState {
    companion object {
        fun empty(): ClubStatsViewState = ClubStatsViewState(
            stats = null,
            isLoading = false,
            isLoadingResults = false,
            selectedMatchType = ProClubMatchType.LEAGUE,
            selectedTopPerformerFilter = ClubTopPerformerFilter.SCORER,
            errorMessage = null,
        )
    }
}
