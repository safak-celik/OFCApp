package com.example.ofcapp.presentation.clubstats.search

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.FeatureAnalyticsEvent
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.data.repository.clubstats.ClubStatsRepository
import com.example.ofcapp.data.repository.clubstats.RecentClubsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlin.time.Duration.Companion.milliseconds

class ClubSearchViewModel(
    private val repository: ClubStatsRepository,
    private val recentClubsRepository: RecentClubsRepository = RecentClubsRepository(),
) : BaseViewModel<ClubSearchViewState, ClubSearchEvent>(ClubSearchViewState()) {
    private var searchJob: Job? = null
    private val summaryJobs = mutableMapOf<Pair<String, String>, Job>()
    private val summarySlots = Semaphore(3)
    private var pendingHistoryClub: ClubDefinition? = null

    override fun onEvent(event: ClubSearchEvent) {
        when (event) {
            is ClubSearchEvent.UpdateQuery -> {
                if (event.query.trim() == state.query.trim()) {
                    updateState { copy(query = event.query) }
                } else {
                    search(event.query)
                }
            }
            ClubSearchEvent.Retry -> search(state.query, immediately = true)
            ClubSearchEvent.LoadHistory -> {
                updateHistory(pendingHistoryClub?.let(recentClubsRepository::record) ?: recentClubsRepository.load())
                updateFavorites(recentClubsRepository.loadFavorites())
            }
            ClubSearchEvent.ClearHistory -> updateHistory(recentClubsRepository.clear().map { emptyList() })
            is ClubSearchEvent.ViewClub -> {
                pendingHistoryClub = event.club
                updateHistory(recentClubsRepository.record(event.club))
            }
            is ClubSearchEvent.ToggleFavorite -> updateFavorites(recentClubsRepository.toggleFavorite(event.club))
            is ClubSearchEvent.LoadClubSummary -> loadClubSummary(event.club, event.retry)
        }
    }

    private fun loadClubSummary(
        club: ClubDefinition,
        retry: Boolean,
    ) {
        val key = club.platform.lowercase() to club.eaClubId
        if (key in state.loadingSummaryKeys || (!retry && key in state.summaries)) return
        updateState { copy(loadingSummaryKeys = loadingSummaryKeys + key, summaries = summaries - key) }
        summaryJobs[key] = viewModelScope.launch {
            try {
                val result =
                    summarySlots.withPermit { repository.loadClubSummary(club) }
                        .map { summary ->
                            ClubSearchSummaryUi(
                                currentDivision = summary.currentDivision,
                                bestDivision = summary.bestDivision,
                                winRatePercent = summary.winRatePercent,
                                errors = summary.errors,
                                lastActivity = summary.lastActivityAt?.let(::getClubLastActivity),
                            )
                        }
                ensureActive()
                updateState { copy(summaries = summaries + (key to result)) }
            } finally {
                if (summaryJobs[key] == coroutineContext[Job]) {
                    summaryJobs.remove(key)
                    updateState { copy(loadingSummaryKeys = loadingSummaryKeys - key) }
                }
            }
        }
    }

    private fun search(
        query: String,
        immediately: Boolean = false,
    ) {
        searchJob?.cancel()
        val normalizedQuery = query.trim()
        updateState {
            copy(
                query = query,
                clubs = if (normalizedQuery == this.query.trim()) clubs else emptyList(),
                isLoading = normalizedQuery.length >= 3,
                error = null,
            )
        }
        if (normalizedQuery.length < 3) return

        searchJob = viewModelScope.launch {
            if (!immediately) delay(400.milliseconds)
            AnalyticsManager.logEvent(FeatureAnalyticsEvent.CLUB_SEARCH_EXECUTED)
            val result = repository.searchClubs(normalizedQuery)
            ensureActive()
            result
                .onSuccess { clubs ->
                    updateState { copy(clubs = clubs, isLoading = false) }
                }
                .onFailure { error ->
                    updateState {
                        copy(isLoading = false, error = error)
                    }
                }
        }
    }

    fun cancelRequests() {
        searchJob?.cancel()
        summaryJobs.values.forEach { it.cancel() }
        summaryJobs.clear()
        updateState { copy(loadingSummaryKeys = emptySet()) }
    }

    private fun updateHistory(result: Result<List<ClubDefinition>>) {
        result
            .onSuccess {
                pendingHistoryClub = null
                updateState { copy(recentClubs = it, historyError = null) }
            }
            .onFailure { updateState { copy(historyError = it) } }
    }

    private fun updateFavorites(result: Result<List<ClubDefinition>>) {
        result
            .onSuccess { updateState { copy(favoriteClubs = it, favoritesError = null) } }
            .onFailure { updateState { copy(favoritesError = it) } }
    }
}
