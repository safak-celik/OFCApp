package com.example.ofcapp.presentation.clubstats.details

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import com.example.ofcapp.domain.repository.SavedLineup
import com.example.ofcapp.presentation.clubstats.ClubTopPerformerFilter
import com.example.ofcapp.presentation.clubstats.TopPerformerMatchStatsDialogUi

data class ClubDetailsViewState(
    val stats: ClubStats? = null,
    val isLoading: Boolean = false,
    val isLoadingLineup: Boolean = false,
    val isLoadingResults: Boolean = false,
    val selectedMatchType: ProClubMatchType = ProClubMatchType.LEAGUE,
    val selectedFilter: ClubTopPerformerFilter = ClubTopPerformerFilter.SCORER,
    val error: Throwable? = null,
    val publicLineup: SavedLineup? = null,
    val lineupError: String? = null,
    val selectedTopPerformerMatchStats: TopPerformerMatchStatsDialogUi? = null,
) : BaseViewState
