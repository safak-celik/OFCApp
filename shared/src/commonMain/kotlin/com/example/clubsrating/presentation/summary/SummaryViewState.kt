package com.example.clubsrating.presentation.summary

import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.feature.poll.domain.model.PlayerSummary
import com.example.clubsrating.feature.poll.domain.model.PotdWinner

data class SummaryViewState(
    val summaryEntries: List<PlayerSummary>,
    val currentPotdWinner: PotdWinner?,
    val isLoading: Boolean,
    val error: AppError?,
) : BaseViewState {
    val screenError: ScreenError?
        get() = error?.let { ScreenError(it, hasData = summaryEntries.isNotEmpty()) }

    companion object {
        fun empty(): SummaryViewState = SummaryViewState(
            summaryEntries = emptyList(),
            currentPotdWinner = null,
            isLoading = false,
            error = null,
        )
    }
}
