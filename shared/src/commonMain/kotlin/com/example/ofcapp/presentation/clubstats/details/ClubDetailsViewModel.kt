package com.example.ofcapp.presentation.clubstats.details

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.data.repository.clubstats.ClubStatsRepository
import com.example.ofcapp.data.repository.lineup.DomainLineupRepository
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import com.example.ofcapp.domain.usecase.clubstats.LoadRecentPlayerMatchStatsUseCase
import com.example.ofcapp.presentation.clubstats.TopPerformerMatchStatsDialogUi
import com.example.ofcapp.presentation.summary.components.RecentMatchStatsChartState
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

class ClubDetailsViewModel(
    val club: ClubDefinition,
    private val repository: ClubStatsRepository,
    private val loadRecentPlayerMatchStatsUseCase: LoadRecentPlayerMatchStatsUseCase,
    lineupRepository: DomainLineupRepository? = null,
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
            ClubDetailsEvent.ConsumeError -> updateState { copy(error = null) }
            is ClubDetailsEvent.ChangeFilter -> updateState { copy(selectedFilter = event.filter) }
            is ClubDetailsEvent.OpenTopPerformerMatchStats -> openTopPerformerMatchStats(event.playerName)
            ClubDetailsEvent.CloseTopPerformerMatchStats -> closeTopPerformerMatchStats()
            is ClubDetailsEvent.SelectTopPerformerMatchStatMetric -> {
                updateState {
                    selectedTopPerformerMatchStats?.let { dialog ->
                        copy(selectedTopPerformerMatchStats = dialog.copy(chartState = dialog.chartState.selectMetric(event.metric)))
                    } ?: this
                }
            }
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
