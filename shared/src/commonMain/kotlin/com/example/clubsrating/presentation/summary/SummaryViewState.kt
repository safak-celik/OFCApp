package com.example.clubsrating.presentation.summary

import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.feature.poll.domain.model.PlayerSummary
import com.example.clubsrating.feature.poll.domain.model.PotdWinner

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
