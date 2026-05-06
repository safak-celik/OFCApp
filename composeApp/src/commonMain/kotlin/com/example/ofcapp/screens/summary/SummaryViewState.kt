package com.example.ofcapp.screens.summary

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.firebase.PlayerSummary
import com.example.ofcapp.usecases.PotdWinner

data class SummaryViewState(
    val summaryEntries: List<PlayerSummary>,
    val currentPotdWinner: PotdWinner?,
    val isLoading: Boolean,
    val errorMessage: String?,
) : BaseViewState {
    companion object {
        fun empty(): SummaryViewState {
            return SummaryViewState(
                summaryEntries = emptyList(),
                currentPotdWinner = null,
                isLoading = false,
                errorMessage = null,
            )
        }
    }
}
