package com.example.ofcapp.presentation.clubstats.search

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.domain.model.clubstats.ClubDivision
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
    val matchNotificationKeys: Set<String> = emptySet(),
    val isSyncingMatchNotifications: Boolean = false,
    val matchNotificationsError: Throwable? = null,
    val notificationPromptClub: ClubDefinition? = null,
    val summaries: Map<Pair<String, String>, Result<ClubSearchSummaryUi>> = emptyMap(),
    val loadingSummaryKeys: Set<Pair<String, String>> = emptySet(),
) : BaseViewState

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
