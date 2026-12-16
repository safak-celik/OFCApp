package com.example.clubsrating.presentation.summary.details

import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.feature.clubstats.presentation.components.RecentMatchStatsChartState

enum class PlayerTrendDirection {
    UP,
    FLAT,
    DOWN,
}

data class IndividualRatingUi(val value: Int, val isValid: Boolean)

data class PlayerRatingEntryUi(
    val pollId: String,
    val createdAtLabel: String,
    val ratingLabel: String,
    val showDividerBelow: Boolean,
    val ratings: List<IndividualRatingUi>,
    val average: Double,
    val isValid: Boolean,
    val invalidReason: String?,
)

data class PlayerRatingsMonthGroupUi(
    val monthKey: String,
    val monthLabel: String,
    val averageLabel: String,
    val count: Int,
    val isExpanded: Boolean,
    val entries: List<PlayerRatingEntryUi>,
    val sortOrder: Int,
)

/**
 * Aggregierte Bewertungsstatistiken für den Spieler.
 * Fasst alle zählerischen Metriken zusammen.
 */
data class RatingsStatistics(
    val ratingCount: Int,
    val validRatingCount: Int,
    val invalidRatingCount: Int,
    val pollCount: Int,
    val potdTitleCount: Int,
    val averageRatingOverall: Double,
    val trend: PlayerTrendDirection?,
) {
    companion object {
        fun empty(): RatingsStatistics = RatingsStatistics(
            ratingCount = 0,
            validRatingCount = 0,
            invalidRatingCount = 0,
            pollCount = 0,
            potdTitleCount = 0,
            averageRatingOverall = 0.0,
            trend = null,
        )
    }
}

data class PlayerRatingsDetailViewState(
    val playerName: String,
    val statistics: RatingsStatistics,
    val monthGroups: List<PlayerRatingsMonthGroupUi>,
    val isLoading: Boolean,
    val error: AppError?,
    val showInfoInvalidBottomSheet: Boolean,
    val recentMatchStats: RecentMatchStatsChartState = RecentMatchStatsChartState(),
) : BaseViewState {
    companion object {
        fun empty(playerName: String = ""): PlayerRatingsDetailViewState = PlayerRatingsDetailViewState(
            playerName = playerName,
            statistics = RatingsStatistics.empty(),
            monthGroups = emptyList(),
            isLoading = true,
            error = null,
            showInfoInvalidBottomSheet = false,
        )
    }
}
