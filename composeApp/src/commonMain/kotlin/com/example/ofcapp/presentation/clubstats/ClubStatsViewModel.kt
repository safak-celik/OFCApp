package com.example.ofcapp.presentation.clubstats

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.data.repository.clubstats.ClubStatsRepository
import com.example.ofcapp.domain.model.clubstats.ClubPlayerStats
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import com.example.ofcapp.domain.model.poll.PlayerRatingEntry
import com.example.ofcapp.domain.usecase.poll.LoadPlayerRatingsUseCase
import com.example.ofcapp.firebase.RatingOutlierPolicy
import com.example.ofcapp.presentation.summary.details.PlayerTrendDirection
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class ClubStatsViewModel(
    private val repository: ClubStatsRepository,
    private val loadPlayerRatingsUseCase: LoadPlayerRatingsUseCase,
    initialState: ClubStatsViewState = ClubStatsViewState.empty(),
) : BaseViewModel<ClubStatsViewState, ClubStatsEvent>(initialState = initialState) {
    init {
        loadStats()
    }

    override fun onEvent(event: ClubStatsEvent) {
        when (event) {
            ClubStatsEvent.Refresh -> loadStats()
            ClubStatsEvent.ConsumeErrorMessage -> updateState { copy(errorMessage = null) }
            is ClubStatsEvent.ChangeMatchType -> {
                updateState { copy(selectedMatchType = event.matchType) }
                loadRecentResults(event.matchType)
            }
            is ClubStatsEvent.ChangeTopPerformerFilter -> {
                updateState { copy(selectedTopPerformerFilter = event.filter) }
            }
            is ClubStatsEvent.OpenLineupPlayerStats -> openLineupPlayerStats(event.playerName)
            ClubStatsEvent.CloseLineupPlayerStats -> updateState { copy(selectedLineupPlayerStats = null) }
        }
    }

    fun topPerformerItems(): List<TopPerformerCardUiModel> = buildTopPerformerItems(
        stats = state.stats,
        filter = state.selectedTopPerformerFilter,
    )

    private fun loadRecentResults(matchType: ProClubMatchType) {
        updateState { copy(isLoadingResults = true) }
        viewModelScope.launch {
            repository.loadRecentResults(matchType)
                .onSuccess { results ->
                    updateState {
                        copy(
                            stats = stats?.copy(recentResults = results),
                            isLoadingResults = false,
                        )
                    }
                }
                .onFailure {
                    updateState { copy(isLoadingResults = false) }
                }
        }
    }

    private fun buildTopPerformerItems(
        stats: ClubStats?,
        filter: ClubTopPerformerFilter,
    ): List<TopPerformerCardUiModel> {
        val players = stats?.playerStats.orEmpty()
        return players
            .sortedWith(
                compareByDescending<ClubPlayerStats> {
                    when (filter) {
                        ClubTopPerformerFilter.SCORER -> it.goals
                        ClubTopPerformerFilter.ASSIST -> it.assists
                        ClubTopPerformerFilter.PASS -> it.passSuccessRate
                    }
                }.thenBy { it.playerName.lowercase() },
            )
            .filter {
                when (filter) {
                    ClubTopPerformerFilter.SCORER -> it.goals > 0
                    ClubTopPerformerFilter.ASSIST -> it.assists > 0
                    ClubTopPerformerFilter.PASS -> it.passSuccessRate > 0
                }
            }
            .take(5)
            .map { player ->
                TopPerformerCardUiModel(
                    playerName = player.playerName,
                    value = when (filter) {
                        ClubTopPerformerFilter.SCORER -> player.goals
                        ClubTopPerformerFilter.ASSIST -> player.assists
                        ClubTopPerformerFilter.PASS -> player.passSuccessRate
                    },
                )
            }
    }

    private fun loadStats() {
        updateState { copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            repository.loadStats()
                .onSuccess { stats ->
                    updateState {
                        copy(
                            stats = stats,
                            isLoading = false,
                            errorMessage = null,
                        )
                    }
                }
                .onFailure { throwable ->
                    updateState {
                        copy(
                            stats = null,
                            isLoading = false,
                            errorMessage = throwable.message ?: "Otis-Pro-Club-Statistiken konnten nicht geladen werden.",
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
        val invalidKeys = RatingOutlierPolicy.detectInvalidEntryKeys(map { it.toOutlierEntry() })
        return filter { entry -> RatingOutlierPolicy.entryKey(entry.toOutlierEntry()) !in invalidKeys }
    }

    private fun calculateTrend(
        playerEntries: List<PlayerRatingEntry>,
        overallAverage: Double,
    ): PlayerTrendDirection? {
        if (playerEntries.size < 2) return null

        val last5Average = playerEntries.take(5).map { it.rating }.average()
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

private fun PlayerRatingEntry.toOutlierEntry(): com.example.ofcapp.firebase.PlayerRatingEntry = com.example.ofcapp.firebase.PlayerRatingEntry(
    playerName = playerName,
    rating = rating,
    voterId = voterId,
    pollId = pollId,
    createdAtMs = createdAtMs,
)
