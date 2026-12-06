package com.example.ofcapp.feature.clubstats.presentation.details

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.domain.repository.SavedLineup
import com.example.ofcapp.feature.clubstats.domain.model.ClubStats
import com.example.ofcapp.feature.clubstats.domain.model.ProClubMatchType
import com.example.ofcapp.feature.clubstats.presentation.ClubTopPerformerFilter
import com.example.ofcapp.feature.clubstats.presentation.TopPerformerMatchStatsDialogUi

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
