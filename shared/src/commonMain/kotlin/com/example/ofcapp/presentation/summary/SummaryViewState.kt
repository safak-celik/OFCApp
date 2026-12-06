package com.example.ofcapp.presentation.summary

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.feature.poll.domain.model.PlayerSummary
import com.example.ofcapp.feature.poll.domain.model.PotdWinner

data class SummaryViewState(
    val summaryEntries: List<PlayerSummary>,
    val currentPotdWinner: PotdWinner?,
    val isLoading: Boolean,
    val errorMessage: String?,
) : BaseViewState {
    companion object {
        fun empty(): SummaryViewState = SummaryViewState(
            summaryEntries = emptyList(),
            currentPotdWinner = null,
            isLoading = false,
            errorMessage = null,
        )
    }
}
