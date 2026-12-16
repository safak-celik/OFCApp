package com.example.clubsrating.feature.clubstats.presentation.details

import androidx.lifecycle.viewModelScope
import com.example.clubsrating.analytics.AnalyticsFilter
import com.example.clubsrating.analytics.AnalyticsSource
import com.example.clubsrating.analytics.trackClubFilter
import com.example.clubsrating.analytics.trackClubPlayerDetailOpened
import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.core.error.toAppError
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType
import com.example.clubsrating.feature.clubstats.domain.repository.ClubPublicLineupRepository
import com.example.clubsrating.feature.clubstats.domain.repository.ClubStatsRepository
import com.example.clubsrating.feature.clubstats.domain.usecase.LoadRecentPlayerMatchStatsUseCase
import com.example.clubsrating.feature.clubstats.presentation.TopPerformerMatchStatsDialogUi
import com.example.clubsrating.feature.clubstats.presentation.components.RecentMatchStatsChartState
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

class ClubDetailsViewModel(
    val club: ClubDefinition,
    private val repository: ClubStatsRepository,
    private val loadRecentPlayerMatchStatsUseCase: LoadRecentPlayerMatchStatsUseCase,
    lineupRepository: ClubPublicLineupRepository? = null,
) : BaseViewModel<ClubDetailsViewState, ClubDetailsEvent>(
    ClubDetailsViewState(isLoadingLineup = lineupRepository != null),
) {
    private var statsJob: Job? = null
    private var resultsJob: Job? = null
    private var lineupJob: Job? = null
    private var topPerformerMatchStatsJob: Job? = null
    private var resultsVersion = 0

    init {
        refresh()
        lineupRepository?.let { lineup ->
            lineupJob = viewModelScope.launch {
                lineup.observePublicLineup(club).collect { result ->
                    result.onSuccess { saved ->
                        updateState { copy(publicLineup = saved, lineupError = null, isLoadingLineup = false) }
                    }.onFailure { error ->
                        updateState {
                            copy(
                                publicLineup = null,
                                lineupError = error.message ?: "Aufstellung konnte nicht geladen werden.",
                                isLoadingLineup = false,
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onEvent(event: ClubDetailsEvent) {
        when (event) {
            ClubDetailsEvent.Refresh -> refresh()
            is ClubDetailsEvent.ChangeFilter -> {
                if (event.filter != state.selectedFilter) {
                    trackClubFilter(AnalyticsSource.CLUB_DETAILS, AnalyticsFilter.TOP_PERFORMER, event.filter)
                }
                updateState { copy(selectedFilter = event.filter) }
            }
            is ClubDetailsEvent.OpenTopPerformerMatchStats -> {
                trackClubPlayerDetailOpened(AnalyticsSource.CLUB_DETAILS)
                openTopPerformerMatchStats(event.playerName)
            }
            ClubDetailsEvent.CloseTopPerformerMatchStats -> closeTopPerformerMatchStats()
            is ClubDetailsEvent.SelectTopPerformerMatchStatMetric -> {
                updateState {
                    selectedTopPerformerMatchStats?.let { dialog ->
                        copy(selectedTopPerformerMatchStats = dialog.copy(chartState = dialog.chartState.selectMetric(event.metric)))
                    } ?: this
                }
            }
            is ClubDetailsEvent.ChangeMatchType -> {
                if (state.selectedMatchType != event.type) {
                    trackClubFilter(AnalyticsSource.CLUB_DETAILS, AnalyticsFilter.MATCH_TYPE, event.type)
                    loadResults(event.type)
                }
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
                                    recentResultsFailure = stats?.recentResultsFailure,
                                    staleResultsSince = stats?.staleResultsSince,
                                )
                            },
                            isLoading = false,
                        )
                    }
                }
                .onFailure { error ->
                    updateState {
                        copy(isLoading = false, error = error.toAppError())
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
                stats = stats?.copy(recentResults = emptyList(), recentResultsError = null, recentResultsFailure = null, staleResultsSince = null),
            )
        }
        resultsJob = viewModelScope.launch {
            val result = repository.loadRecentResultsWithFallback(club, matchType)
            ensureActive()
            result
                .onSuccess { cached ->
                    updateState {
                        copy(
                            stats = stats?.copy(
                                recentResults = cached.results,
                                recentResultsError = null,
                                recentResultsFailure = null,
                                staleResultsSince = cached.staleSince,
                                staleError = cached.staleError ?: stats?.staleError.takeIf { stats?.staleStatsSince != null },
                            ),
                            isLoadingResults = false,
                        )
                    }
                }
                .onFailure { error ->
                    updateState {
                        copy(
                            stats = stats?.copy(recentResultsError = error.message.orEmpty(), recentResultsFailure = error.toAppError()),
                            isLoadingResults = false,
                        )
                    }
                }
        }
    }

    fun cancelRequests() {
        statsJob?.cancel()
        resultsJob?.cancel()
        lineupJob?.cancel()
        topPerformerMatchStatsJob?.cancel()
    }

    private fun openTopPerformerMatchStats(playerName: String) {
        val normalizedPlayerName = playerName.trim()
        if (normalizedPlayerName.isEmpty()) return

        topPerformerMatchStatsJob?.cancel()
        updateState {
            copy(
                selectedTopPerformerMatchStats = TopPerformerMatchStatsDialogUi(
                    playerName = normalizedPlayerName,
                ),
            )
        }
        topPerformerMatchStatsJob = viewModelScope.launch {
            val result = loadRecentPlayerMatchStatsUseCase(club, normalizedPlayerName)
            ensureActive()
            updateState {
                val dialog = selectedTopPerformerMatchStats
                if (dialog?.playerName != normalizedPlayerName) {
                    this
                } else {
                    copy(
                        selectedTopPerformerMatchStats = dialog.copy(
                            chartState = RecentMatchStatsChartState.fromResult(result, dialog.chartState.selectedMetric),
                            isLoading = false,
                        ),
                    )
                }
            }
        }
    }

    private fun closeTopPerformerMatchStats() {
        topPerformerMatchStatsJob?.cancel()
        topPerformerMatchStatsJob = null
        updateState { copy(selectedTopPerformerMatchStats = null) }
    }
}
