package com.example.ofcapp.screens.clubstats.details

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.screens.clubstats.OtisProClubPlayerStats

data class PlayerDetailViewState(
    val playerName: String,
    val playerStats: OtisProClubPlayerStats?,
    val isLoading: Boolean,
    val errorMessage: String?
) : BaseViewState {
    companion object {
        fun empty(playerName: String): PlayerDetailViewState {
            return PlayerDetailViewState(
                playerName = playerName,
                playerStats = null,
                isLoading = false,
                errorMessage = null
            )
        }
    }
}

