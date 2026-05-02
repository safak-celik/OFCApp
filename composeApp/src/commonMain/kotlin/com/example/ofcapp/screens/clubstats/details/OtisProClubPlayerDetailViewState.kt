package com.example.ofcapp.screens.clubstats.details

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.screens.clubstats.OtisProClubPlayerStats

data class OtisProClubPlayerDetailViewState(
    val playerName: String,
    val playerStats: OtisProClubPlayerStats?,
    val isLoading: Boolean,
    val errorMessage: String?
) : BaseViewState {
    companion object {
        fun empty(playerName: String): OtisProClubPlayerDetailViewState {
            return OtisProClubPlayerDetailViewState(
                playerName = playerName,
                playerStats = null,
                isLoading = false,
                errorMessage = null
            )
        }
    }
}

