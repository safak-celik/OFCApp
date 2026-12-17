package com.example.clubsrating.presentation.summary

import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.feature.poll.domain.model.PlayerSummary
import com.example.clubsrating.feature.poll.domain.model.PotdWinner

/** What is still going to happen to the results on screen. */
enum class SummaryRoundStatus {
    /** The user has voted, the round is still open for others. */
    WAITING_FOR_OTHERS,

    /** The round is over and the server has not published its result yet. */
    CALCULATING,
}

data class SummaryViewState(
    val summaryEntries: List<PlayerSummary>,
    val currentPotdWinner: PotdWinner?,
    val isLoading: Boolean,
    val error: AppError?,
    val roundStatus: SummaryRoundStatus? = null,
    /** The result that was waited for has just appeared. Consumed by the screen. */
    val hasResultArrived: Boolean = false,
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
