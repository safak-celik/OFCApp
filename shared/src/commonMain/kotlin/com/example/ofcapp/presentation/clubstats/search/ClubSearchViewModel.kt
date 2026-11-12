package com.example.ofcapp.presentation.clubstats.search

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.FeatureAnalyticsEvent
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.data.repository.clubstats.ClubStatsRepository
import com.example.ofcapp.data.repository.clubstats.RecentClubsRepository
import com.example.ofcapp.demo.DemoTeam
import com.example.ofcapp.domain.repository.FavoriteMatchSubscriptionsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlin.time.Duration.Companion.milliseconds

class ClubSearchViewModel(
    private val repository: ClubStatsRepository,
    private val recentClubsRepository: RecentClubsRepository,
    private val matchSubscriptionsRepository: FavoriteMatchSubscriptionsRepository,
) : BaseViewModel<ClubSearchViewState, ClubSearchEvent>(ClubSearchViewState(matchNotificationsAvailable = !DemoTeam.isSession)) {
    private var searchJob: Job? = null
    private var refreshJob: Job? = null
    private val summaryJobs = mutableMapOf<Pair<String, String>, Job>()
    private val summarySlots = Semaphore(3)
    private var pendingHistoryClub: ClubDefinition? = null
    private var matchNotificationsJob: Job? = null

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
            ClubSearchEvent.Refresh -> refresh()
            ClubSearchEvent.LoadHistory -> {
                updateHistory(pendingHistoryClub?.let(recentClubsRepository::record) ?: recentClubsRepository.load())
                updateFavorites(recentClubsRepository.loadFavorites())
            }
            ClubSearchEvent.ClearHistory -> updateHistory(recentClubsRepository.clear().map { emptyList() })
            is ClubSearchEvent.ViewClub -> {
                pendingHistoryClub = event.club
                updateHistory(recentClubsRepository.record(event.club))
            }
            is ClubSearchEvent.ToggleFavorite -> {
                val wasFavorite = state.favoriteClubs.any {
                    it.eaClubId == event.club.eaClubId && it.platform.equals(event.club.platform, ignoreCase = true)
                }
                val result = recentClubsRepository.toggleFavorite(event.club)
                updateFavorites(result)
                if (result.isSuccess) {
                    updateHistory(recentClubsRepository.load())
                    updateState { copy(notificationPromptClub = if (wasFavorite || !matchNotificationsAvailable) null else event.club) }
                }
            }
            is ClubSearchEvent.SetMatchNotifications -> {
                recentClubsRepository.setMatchNotifications(event.club, event.enabled)
                    .onSuccess {
                        updateState {
                            copy(notificationPromptClub = null, matchNotificationKeys = it.map { subscription -> subscription.key }.toSet())
                        }
                        synchronizeMatchNotifications()
                    }
                    .onFailure { error -> updateState { copy(matchNotificationsError = error) } }
            }
            ClubSearchEvent.DismissNotificationPrompt -> updateState { copy(notificationPromptClub = null) }
            ClubSearchEvent.RetryMatchNotifications -> loadMatchNotifications()
            is ClubSearchEvent.LoadClubSummary -> loadClubSummary(event.club, event.retry)
        }
    }

    private fun loadClubSummary(
        club: ClubDefinition,
        retry: Boolean,
    ): Job? {
        val key = club.platform.lowercase() to club.eaClubId
        if ((key in state.loadingSummaryKeys && !retry) || (!retry && key in state.summaries)) return null
        summaryJobs[key]?.cancel()
        updateState { copy(loadingSummaryKeys = loadingSummaryKeys + key, summaries = summaries - key) }
        val job =
            viewModelScope.launch {
                try {
                    val result = loadClubSummaryResult(club)
                    ensureActive()
                    updateState { copy(summaries = summaries + (key to result)) }
                } finally {
                    if (summaryJobs[key] == coroutineContext[Job]) {
                        summaryJobs.remove(key)
                        updateState { copy(loadingSummaryKeys = loadingSummaryKeys - key) }
                    }
                }
            }
        summaryJobs[key] = job
        return job
    }

    private suspend fun loadClubSummaryResult(club: ClubDefinition): Result<ClubSearchSummaryUi> =
        summarySlots.withPermit { repository.loadClubSummary(club) }
            .map { summary ->
                ClubSearchSummaryUi(
                    currentDivision = summary.currentDivision,
                    bestDivision = summary.bestDivision,
                    winRatePercent = summary.winRatePercent,
                    totalMatches = summary.totalMatches,
                    errors = summary.errors,
                    lastActivity = summary.lastActivityAt?.let(::getClubLastActivity),
                    leaderboardRank = summary.leaderboardRank,
                    staleSince = summary.staleSince,
                )
            }

    private fun refresh() {
        if (refreshJob?.isActive == true) return
        searchJob?.cancel()
        updateState { copy(isRefreshing = true, isLoading = false, error = null) }
        refreshJob =
            viewModelScope.launch {
                try {
                    updateHistory(pendingHistoryClub?.let(recentClubsRepository::record) ?: recentClubsRepository.load())
                    updateFavorites(recentClubsRepository.loadFavorites())
                    val query = state.query.trim()
                    if (query.length >= 3) {
                        repository.searchClubs(query)
                            .also { ensureActive() }
                            .onSuccess { clubs -> updateState { copy(clubs = clubs, error = null) } }
                            .onFailure { error -> updateState { copy(error = error) } }
                    }
                    refreshVisibleSummaries()
                } finally {
                    updateState { copy(isRefreshing = false) }
                }
            }
    }

    private suspend fun refreshVisibleSummaries() {
        summaryJobs.values.forEach(Job::cancel)
        summaryJobs.clear()
        updateState { copy(loadingSummaryKeys = emptySet()) }
        val visibleClubs =
            if (state.query.trim().length >= 3) {
                state.clubs
            } else {
                state.favoriteClubs + state.recentClubs
            }
        val jobs =
            visibleClubs
                .distinctBy { it.platform.lowercase() to it.eaClubId }
                .mapNotNull { loadClubSummary(it, retry = true) }
        jobs.joinAll()
    }

    private fun search(
        query: String,
        immediately: Boolean = false,
    ) {
        refreshJob?.cancel()
        searchJob?.cancel()
        val normalizedQuery = query.trim()
        updateState {
            copy(
                query = query,
                clubs = if (normalizedQuery == this.query.trim()) clubs else emptyList(),
                isLoading = normalizedQuery.length >= 3,
                isRefreshing = false,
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
        refreshJob?.cancel()
        searchJob?.cancel()
        summaryJobs.values.forEach { it.cancel() }
        summaryJobs.clear()
        updateState { copy(loadingSummaryKeys = emptySet(), isRefreshing = false) }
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
            .onSuccess {
                updateState { copy(favoriteClubs = it, favoritesError = null) }
                loadMatchNotifications()
            }
            .onFailure { updateState { copy(favoritesError = it) } }
    }

    private fun loadMatchNotifications() {
        recentClubsRepository.loadMatchSubscriptions()
            .onSuccess {
                updateState { copy(matchNotificationKeys = it.map { subscription -> subscription.key }.toSet()) }
                synchronizeMatchNotifications()
            }
            .onFailure { error -> updateState { copy(matchNotificationsError = error) } }
    }

    private fun synchronizeMatchNotifications() {
        matchNotificationsJob?.cancel()
        updateState { copy(isSyncingMatchNotifications = true, matchNotificationsError = null) }
        matchNotificationsJob = viewModelScope.launch {
            val result = matchSubscriptionsRepository.synchronize()
            ensureActive()
            updateState { copy(isSyncingMatchNotifications = false, matchNotificationsError = result.exceptionOrNull()) }
        }
    }
}
