package com.example.ofcapp.presentation.clubstats.search

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.data.repository.clubstats.ClubSearchSummary

data class ClubSearchViewState(
    val query: String = "",
    val clubs: List<ClubDefinition> = emptyList(),
    val isLoading: Boolean = false,
    val error: Throwable? = null,
    val recentClubs: List<ClubDefinition> = emptyList(),
    val favoriteClubs: List<ClubDefinition> = emptyList(),
    val historyError: Throwable? = null,
    val favoritesError: Throwable? = null,
    val summaries: Map<Pair<String, String>, Result<ClubSearchSummary>> = emptyMap(),
    val loadingSummaryKeys: Set<Pair<String, String>> = emptySet(),
) : BaseViewState
