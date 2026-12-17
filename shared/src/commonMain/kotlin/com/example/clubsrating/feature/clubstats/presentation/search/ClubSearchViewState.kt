package com.example.clubsrating.feature.clubstats.presentation.search

import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.feature.clubstats.domain.model.CachedClubResults
import com.example.clubsrating.feature.clubstats.domain.model.ClubDivision
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import com.example.clubsrating.feature.clubstats.domain.model.FavoriteMatchSubscription
import kotlin.time.Instant

data class ClubSearchViewState(
    val query: String = "",
    val clubs: List<ClubDefinition> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: Throwable? = null,
    val recentClubs: List<ClubDefinition> = emptyList(),
    val favoriteClubs: List<ClubDefinition> = emptyList(),
    val historyError: Throwable? = null,
    val favoritesError: Throwable? = null,
    val matchNotificationsAvailable: Boolean = true,
    val matchSubscriptions: List<FavoriteMatchSubscription> = emptyList(),
    val isSyncingMatchNotifications: Boolean = false,
    val matchNotificationsError: Throwable? = null,
    val notificationPromptClub: ClubDefinition? = null,
    val summaries: Map<Pair<String, String>, Result<ClubSearchSummaryUi>> = emptyMap(),
    val loadingSummaryKeys: Set<Pair<String, String>> = emptySet(),
    val showComparison: Boolean = false,
    val comparisonStarted: Boolean = false,
    val comparisonClubs: List<ClubDefinition> = emptyList(),
    val comparisonResults: Map<String, Result<ClubStats>> = emptyMap(),
    val comparisonRecentResults: Map<String, Result<CachedClubResults>> = emptyMap(),
    val comparisonLoadingKeys: Set<String> = emptySet(),
) : BaseViewState {
    val matchNotificationKeys: Set<String> get() = matchSubscriptions.map { it.key }.toSet()
}

data class ClubSearchSummaryUi(
    val currentDivision: ClubDivision?,
    val bestDivision: ClubDivision?,
    val winRatePercent: Int?,
    val totalMatches: Int? = null,
    val errors: List<String> = emptyList(),
    val lastActivity: ClubLastActivity? = null,
    val leaderboardRank: Int? = null,
    val staleSince: Instant? = null,
)
