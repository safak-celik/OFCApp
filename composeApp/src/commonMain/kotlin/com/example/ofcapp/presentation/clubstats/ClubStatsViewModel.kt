package com.example.ofcapp.presentation.clubstats

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.data.repository.clubstats.ClubStatsRepository
import com.example.ofcapp.domain.model.clubstats.ClubPlayerCategory
import com.example.ofcapp.domain.model.clubstats.ClubPlayerStats
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import kotlinx.coroutines.launch

class ClubStatsViewModel(private val repository: ClubStatsRepository, initialState: ClubStatsViewState = ClubStatsViewState.empty()) :
    BaseViewModel<ClubStatsViewState, ClubStatsEvent>(initialState = initialState) {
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
        }
    }

    fun topPerformerItems(): List<TopPerformerCardUiModel> = buildTopPerformerItems(
        stats = state.stats,
        filter = state.selectedTopPerformerFilter,
    )

    fun playerCategorySections(): List<ClubPlayerCategorySectionUi> = buildPlayerCategorySections(state.stats)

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

    private fun buildPlayerCategorySections(stats: ClubStats?): List<ClubPlayerCategorySectionUi> {
        val categories =
            listOf(
                ClubPlayerCategory.GOALKEEPER,
                ClubPlayerCategory.DEFENDER,
                ClubPlayerCategory.MIDFIELDER,
                ClubPlayerCategory.STRIKER,
            )

        return categories.mapNotNull { category ->
            val players = stats?.playersByCategory?.get(category).orEmpty().sortedBy { it.lowercase() }
            if (players.isEmpty()) {
                null
            } else {
                ClubPlayerCategorySectionUi(category = category, players = players)
            }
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
}
