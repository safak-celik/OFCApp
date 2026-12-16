package com.example.clubsrating.feature.clubstats.presentation

import androidx.lifecycle.viewModelScope
import com.example.clubsrating.analytics.AnalyticsFilter
import com.example.clubsrating.analytics.AnalyticsSource
import com.example.clubsrating.analytics.trackClubFilter
import com.example.clubsrating.analytics.trackClubPlayerDetailOpened
import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.config.ActiveClub
import com.example.clubsrating.core.error.toAppError
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType
import com.example.clubsrating.feature.clubstats.domain.repository.ClubStatsRepository
import com.example.clubsrating.feature.clubstats.domain.usecase.LoadRecentPlayerMatchStatsUseCase
import com.example.clubsrating.feature.clubstats.presentation.components.RecentMatchStatsChartState
import com.example.clubsrating.feature.poll.domain.model.PlayerRatingEntry
import com.example.clubsrating.feature.poll.domain.policy.RatingOutlierPolicy
import com.example.clubsrating.feature.poll.domain.usecase.poll.LoadPlayerRatingsUseCase
import com.example.clubsrating.presentation.summary.details.PlayerTrendDirection
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class ClubStatsViewModel(
    private val repository: ClubStatsRepository,
    private val loadPlayerRatingsUseCase: LoadPlayerRatingsUseCase,
    private val loadRecentPlayerMatchStatsUseCase: LoadRecentPlayerMatchStatsUseCase,
    initialState: ClubStatsViewState = ClubStatsViewState.empty(),
) : BaseViewModel<ClubStatsViewState, ClubStatsEvent>(initialState = initialState) {
    private var topPerformerMatchStatsJob: Job? = null

    init {
        loadStats()
    }

    override fun onEvent(event: ClubStatsEvent) {
        when (event) {
            ClubStatsEvent.Refresh -> loadStats()
            is ClubStatsEvent.ChangeMatchType -> {
                if (event.matchType != state.selectedMatchType) {
                    trackClubFilter(AnalyticsSource.OWN_CLUB, AnalyticsFilter.MATCH_TYPE, event.matchType)
                }
                updateState { copy(selectedMatchType = event.matchType) }
                loadRecentResults(event.matchType)
            }
            is ClubStatsEvent.ChangeTopPerformerFilter -> {
                if (event.filter != state.selectedTopPerformerFilter) {
                    trackClubFilter(AnalyticsSource.OWN_CLUB, AnalyticsFilter.TOP_PERFORMER, event.filter)
                }
                updateState { copy(selectedTopPerformerFilter = event.filter) }
            }
            is ClubStatsEvent.OpenLineupPlayerStats -> {
                trackClubPlayerDetailOpened(AnalyticsSource.OWN_CLUB)
                openLineupPlayerStats(event.playerName)
            }
            ClubStatsEvent.CloseLineupPlayerStats -> updateState { copy(selectedLineupPlayerStats = null) }
            is ClubStatsEvent.OpenTopPerformerMatchStats -> {
                trackClubPlayerDetailOpened(AnalyticsSource.OWN_CLUB)
                openTopPerformerMatchStats(event.playerName)
            }
            ClubStatsEvent.CloseTopPerformerMatchStats -> closeTopPerformerMatchStats()
            is ClubStatsEvent.SelectTopPerformerMatchStatMetric -> {
                updateState {
                    selectedTopPerformerMatchStats?.let { dialog ->
                        copy(selectedTopPerformerMatchStats = dialog.copy(chartState = dialog.chartState.selectMetric(event.metric)))
                    } ?: this
                }
            }
        }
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
            val result = loadRecentPlayerMatchStatsUseCase(normalizedPlayerName)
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

    private fun loadRecentResults(matchType: ProClubMatchType) {
        updateState { copy(isLoadingResults = true) }
        viewModelScope.launch {
            repository.loadRecentResultsWithFallback(ActiveClub.current, matchType)
                .onSuccess { cached ->
                    updateState {
                        if (selectedMatchType != matchType) {
                            this
                        } else {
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
                }
                .onFailure { throwable ->
                    updateState {
                        if (selectedMatchType != matchType) {
                            this
                        } else {
                            copy(
                                stats = stats?.copy(
                                    recentResults = emptyList(),
                                    recentResultsError = throwable.message.orEmpty(),
                                    recentResultsFailure = throwable.toAppError(),
                                    staleResultsSince = null,
                                ),
                                isLoadingResults = false,
                            )
                        }
                    }
                }
        }
    }

    private fun loadStats() {
        if (state.isLoading) return
        val matchType = state.selectedMatchType
        updateState { copy(isLoading = true, error = null) }

        viewModelScope.launch {
            repository.loadStats(ActiveClub.current, matchType)
                .onSuccess { refreshedStats ->
                    updateState {
                        copy(
                            stats = if (selectedMatchType == matchType) {
                                refreshedStats
                            } else {
                                refreshedStats.copy(
                                    recentResults = stats?.recentResults.orEmpty(),
                                    recentResultsError = stats?.recentResultsError,
                                    recentResultsFailure = stats?.recentResultsFailure,
                                    staleResultsSince = stats?.staleResultsSince,
                                )
                            },
                            isLoading = false,
                            error = null,
                        )
                    }
                }
                .onFailure { throwable ->
                    updateState {
                        copy(
                            isLoading = false,
                            error = throwable.toAppError(),
                        )
                    }
                }
        }
    }

    private fun openLineupPlayerStats(playerName: String) {
        val normalizedPlayerName = playerName.trim()
        if (normalizedPlayerName.isEmpty()) return

        val playerStats = state.stats?.playerStats?.find { it.playerName.matchesPlayerName(normalizedPlayerName) }
        updateState {
            copy(
                selectedLineupPlayerStats = LineupPlayerStatsDialogUi(
                    playerName = playerStats?.playerName ?: normalizedPlayerName,
                    averageRating = null,
                    trend = null,
                    goals = playerStats?.goals ?: 0,
                    assists = playerStats?.assists ?: 0,
                    passSuccessRate = playerStats?.passSuccessRate ?: 0,
                    tackleSuccessRate = playerStats?.tackleSuccessRate,
                    isLoading = true,
                    errorMessage = null,
                ),
            )
        }

        viewModelScope.launch {
            loadPlayerRatingsUseCase(normalizedPlayerName)
                .onSuccess { entries ->
                    val validEntries = entries.filterValidRatings()
                    val averageRating =
                        if (validEntries.isEmpty()) {
                            null
                        } else {
                            validEntries.map { it.rating }.average().roundedToSingleDecimal()
                        }
                    val trend = averageRating?.let { calculateTrend(validEntries, it) }

                    updateState {
                        copy(
                            selectedLineupPlayerStats = selectedLineupPlayerStats
                                ?.takeIf { it.playerName.matchesPlayerName(normalizedPlayerName) }
                                ?.copy(
                                    averageRating = averageRating,
                                    trend = trend,
                                    isLoading = false,
                                    errorMessage = null,
                                ),
                        )
                    }
                }
                .onFailure { throwable ->
                    updateState {
                        copy(
                            selectedLineupPlayerStats = selectedLineupPlayerStats
                                ?.takeIf { it.playerName.matchesPlayerName(normalizedPlayerName) }
                                ?.copy(
                                    isLoading = false,
                                    errorMessage = throwable.message ?: "Spielerstatistiken konnten nicht geladen werden.",
                                ),
                        )
                    }
                }
        }
    }

    private fun List<PlayerRatingEntry>.filterValidRatings(): List<PlayerRatingEntry> {
        if (isEmpty()) return emptyList()
        val invalidKeys = RatingOutlierPolicy.detectInvalidEntryKeys(this)
        return filter { entry -> RatingOutlierPolicy.entryKey(entry) !in invalidKeys }
    }

    private fun calculateTrend(
        playerEntries: List<PlayerRatingEntry>,
        overallAverage: Double,
    ): PlayerTrendDirection? {
        if (playerEntries.size < 2) return null

        val last5Average = playerEntries.take(10).map { it.rating }.average()
        return when {
            last5Average > overallAverage + 0.1 -> PlayerTrendDirection.UP
            last5Average < overallAverage - 0.1 -> PlayerTrendDirection.DOWN
            else -> PlayerTrendDirection.FLAT
        }
    }
}

private fun String.matchesPlayerName(playerName: String): Boolean = normalizedPlayerNameKey() == playerName.normalizedPlayerNameKey()

private fun String.normalizedPlayerNameKey(): String = trim()
    .lowercase()
    .replace(Regex("\\s+"), "")

private fun Double.roundedToSingleDecimal(): Double = (this * 10.0).roundToInt() / 10.0
