package com.example.ofcapp.screens.clubstats

import com.example.ofcapp.base.BaseViewState

data class OtisProClubStatsViewState(
    val stats: OtisProClubStats?,
    val isLoading: Boolean,
    val errorMessage: String?
) : BaseViewState {
    companion object {
        fun empty(): OtisProClubStatsViewState {
            return OtisProClubStatsViewState(
                stats = null,
                isLoading = false,
                errorMessage = null
            )
        }
    }
}

