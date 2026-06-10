package com.example.ofcapp.screens.clubstats

import com.example.ofcapp.base.BaseViewState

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
