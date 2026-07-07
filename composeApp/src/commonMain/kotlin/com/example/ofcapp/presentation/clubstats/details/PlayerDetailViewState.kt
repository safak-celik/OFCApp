package com.example.ofcapp.presentation.clubstats.details

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.domain.model.clubstats.ClubPlayerStats

data class PlayerDetailViewState(val playerName: String, val playerStats: ClubPlayerStats?, val isLoading: Boolean, val errorMessage: String?) :
    BaseViewState {
    companion object {
        fun empty(playerName: String): PlayerDetailViewState = PlayerDetailViewState(
            playerName = playerName,
            playerStats = null,
            isLoading = true,
            errorMessage = null,
        )
    }
}
