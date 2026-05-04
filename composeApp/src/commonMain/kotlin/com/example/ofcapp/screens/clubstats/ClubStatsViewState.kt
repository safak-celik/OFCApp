package com.example.ofcapp.screens.clubstats

import com.example.ofcapp.base.BaseViewState

data class ClubStatsViewState(
    val stats: OtisProClubStats?,
    val isLoading: Boolean,
    val errorMessage: String?
) : BaseViewState {
    companion object {
        fun empty(): ClubStatsViewState {
            return ClubStatsViewState(
                stats = null,
                isLoading = false,
                errorMessage = null
            )
        }
    }
}

