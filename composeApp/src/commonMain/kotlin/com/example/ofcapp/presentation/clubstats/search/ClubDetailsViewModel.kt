package com.example.ofcapp.presentation.clubstats.search

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseEvent
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.data.repository.clubstats.ClubStatsRepository
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import com.example.ofcapp.presentation.clubstats.ClubTopPerformerFilter
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

data class ClubDetailsViewState(
    val stats: ClubStats? = null,
    val isLoading: Boolean = false,
    val isLoadingResults: Boolean = false,
    val selectedMatchType: ProClubMatchType = ProClubMatchType.LEAGUE,
    val selectedFilter: ClubTopPerformerFilter = ClubTopPerformerFilter.SCORER,
    val error: Throwable? = null,
) : BaseViewState

sealed interface ClubDetailsEvent : BaseEvent {
    data object Refresh : ClubDetailsEvent
    data object ConsumeError : ClubDetailsEvent
    data class ChangeMatchType(val type: ProClubMatchType) : ClubDetailsEvent
    data class ChangeFilter(val filter: ClubTopPerformerFilter) : ClubDetailsEvent
}

class ClubDetailsViewModel(
    val club: ClubDefinition,
    private val repository: ClubStatsRepository,
) : BaseViewModel<ClubDetailsViewState, ClubDetailsEvent>(ClubDetailsViewState()) {
    private var statsJob: Job? = null
    private var resultsJob: Job? = null
    private var resultsVersion = 0

    init {
        refresh()
    }

    override fun onEvent(event: ClubDetailsEvent) {
        when (event) {
            ClubDetailsEvent.Refresh -> refresh()
            ClubDetailsEvent.ConsumeError -> updateState { copy(error = null) }
            is ClubDetailsEvent.ChangeFilter -> updateState { copy(selectedFilter = event.filter) }
            is ClubDetailsEvent.ChangeMatchType -> {
                if (state.selectedMatchType != event.type) loadResults(event.type)
            }
        }
    }

    private fun refresh() {
        if (state.isLoading) return
        resultsJob?.cancel()
        val version = ++resultsVersion
        val matchType = state.selectedMatchType
        updateState { copy(isLoading = true, isLoadingResults = false, error = null) }
        statsJob = viewModelScope.launch {
            val result = repository.loadStats(club, matchType)
            ensureActive()
            result
                .onSuccess { loadedStats ->
                    updateState {
                        copy(
                            stats = if (version == resultsVersion) {
                                loadedStats
                            } else {
                                loadedStats.copy(
                                    recentResults = stats?.recentResults.orEmpty(),
                                    recentResultsError = stats?.recentResultsError,
                                )
                            },
                            isLoading = false,
                        )
                    }
                }
                .onFailure { error ->
                    updateState {
                        copy(isLoading = false, error = error)
                    }
                }
        }
    }

    private fun loadResults(matchType: ProClubMatchType) {
        resultsJob?.cancel()
        ++resultsVersion
        updateState {
            copy(
                selectedMatchType = matchType,
                isLoadingResults = true,
                stats = stats?.copy(recentResults = emptyList(), recentResultsError = null),
            )
        }
        resultsJob = viewModelScope.launch {
            val result = repository.loadRecentResults(club, matchType)
            ensureActive()
            result
                .onSuccess { results ->
                    updateState { copy(stats = stats?.copy(recentResults = results, recentResultsError = null), isLoadingResults = false) }
                }
                .onFailure { error ->
                    updateState {
                        copy(
                            stats = stats?.copy(recentResultsError = error.message.orEmpty()),
                            isLoadingResults = false,
                        )
                    }
                }
        }
    }

    fun cancelRequests() {
        statsJob?.cancel()
        resultsJob?.cancel()
    }
}
