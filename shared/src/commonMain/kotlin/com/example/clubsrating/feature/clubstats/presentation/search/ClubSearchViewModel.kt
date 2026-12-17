package com.example.clubsrating.feature.clubstats.presentation.search

import androidx.lifecycle.viewModelScope
import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.AnalyticsParamKey
import com.example.clubsrating.analytics.FeatureAnalyticsEvent
import com.example.clubsrating.analytics.trackMatchNotificationsToggled
import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.demo.DemoTeam
import com.example.clubsrating.domain.model.config.DomainClubDefinition
import com.example.clubsrating.feature.clubstats.domain.model.CachedClubResults
import com.example.clubsrating.feature.clubstats.domain.model.FavoriteMatchSubscription
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType
import com.example.clubsrating.feature.clubstats.domain.repository.ClubStatsRepository
import com.example.clubsrating.feature.clubstats.domain.repository.FavoriteMatchSubscriptionsRepository
import com.example.clubsrating.feature.clubstats.domain.repository.RecentClubsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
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
    private val matchNotificationsMutex = Mutex()
    private var pendingMatchNotificationRequests = 0
    private val comparisonJobs = mutableMapOf<String, Job>()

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
                loadMatchNotifications()
            }
            ClubSearchEvent.ClearHistory -> {
                AnalyticsManager.logEvent(FeatureAnalyticsEvent.HISTORY_CLEARED)
                updateHistory(recentClubsRepository.clear().map { emptyList() })
            }
            is ClubSearchEvent.ViewClub -> {
                pendingHistoryClub = event.club
                updateHistory(recentClubsRepository.record(event.club))
            }
            is ClubSearchEvent.ToggleFavorite -> {
                val wasFavorite = state.favoriteClubs.any {
                    it.eaClubId == event.club.eaClubId && it.platform.equals(event.club.platform, ignoreCase = true)
                }
                AnalyticsManager.logEvent(FeatureAnalyticsEvent.FAVORITE_TOGGLED, mapOf(AnalyticsParamKey.ENABLED to !wasFavorite))
                val result = recentClubsRepository.toggleFavorite(event.club)
                updateFavorites(result)
                if (result.isSuccess) {
                    updateHistory(recentClubsRepository.load())
                    updateState { copy(notificationPromptClub = if (wasFavorite || !matchNotificationsAvailable) null else event.club) }
                    if (wasFavorite) setMatchNotifications(event.club, enabled = false)
                }
            }
            is ClubSearchEvent.SetMatchNotifications -> {
                trackMatchNotificationsToggled(event.enabled)
                updateState { copy(notificationPromptClub = null) }
                setMatchNotifications(event.club, event.enabled)
            }
            ClubSearchEvent.DismissNotificationPrompt -> updateState { copy(notificationPromptClub = null) }
            ClubSearchEvent.RetryMatchNotifications -> loadMatchNotifications()
            is ClubSearchEvent.LoadClubSummary -> loadClubSummary(event.club, event.retry)
            ClubSearchEvent.OpenComparison -> {
                AnalyticsManager.logEvent(FeatureAnalyticsEvent.CLUB_COMPARISON_OPENED)
                updateState { copy(showComparison = true, comparisonStarted = false, comparisonClubs = emptyList()) }
            }
            ClubSearchEvent.CloseComparison -> {
                cancelComparison()
                updateState { copy(showComparison = false, comparisonStarted = false, comparisonClubs = emptyList()) }
            }
            is ClubSearchEvent.ToggleComparisonClub -> {
                if (!state.showComparison || state.comparisonStarted) return
                val key = ClubDefinition.eaSearchKey(event.club.platform, event.club.eaClubId)
                updateState {
                    val selected = comparisonClubs.any { ClubDefinition.eaSearchKey(it.platform, it.eaClubId) == key }
                    val isFavorite = favoriteClubs.any { ClubDefinition.eaSearchKey(it.platform, it.eaClubId) == key }
                    copy(
                        comparisonClubs = when {
                            selected -> comparisonClubs.filterNot { ClubDefinition.eaSearchKey(it.platform, it.eaClubId) == key }
                            isFavorite && comparisonClubs.size < 2 -> comparisonClubs + event.club
                            else -> comparisonClubs
                        },
                    )
                }
            }
            ClubSearchEvent.StartComparison -> {
                if (state.showComparison && !state.comparisonStarted && state.comparisonClubs.size == 2) {
                    AnalyticsManager.logEvent(FeatureAnalyticsEvent.CLUB_COMPARISON_STARTED)
                    updateState { copy(comparisonStarted = true) }
                    state.comparisonClubs.forEach(::loadComparisonClub)
                }
            }
            is ClubSearchEvent.RetryComparisonClub -> {
                if (state.comparisonStarted && event.club in state.comparisonClubs) loadComparisonClub(event.club)
            }
            ClubSearchEvent.EditComparison -> {
                cancelComparison()
                updateState { copy(comparisonStarted = false) }
            }
        }
    }

    private fun loadComparisonClub(club: ClubDefinition) {
        val key = ClubDefinition.eaSearchKey(club.platform, club.eaClubId)
        comparisonJobs.remove(key)?.cancel()
        updateState {
            copy(
                comparisonLoadingKeys = comparisonLoadingKeys + key,
                comparisonResults = comparisonResults - key,
                comparisonRecentResults = comparisonRecentResults - key,
            )
        }
        comparisonJobs[key] = viewModelScope.launch {
            val (result, recentResults) = coroutineScope {
                val additionalResults = ProClubMatchType.entries.filter { it != ProClubMatchType.LEAGUE }
                    .map { type -> async { repository.loadRecentResultsWithFallback(club, type, maxResults = 5) } }
                val stats = repository.loadStats(club)
                val others = additionalResults.awaitAll()
                val league = stats.mapCatching {
                    if (it.recentResultsError != null) error(it.recentResultsError)
                    CachedClubResults(it.recentResults, it.staleResultsSince)
                }
                val all = listOf(league) + others
                val error = all.firstNotNullOfOrNull { it.exceptionOrNull() }
                val recent = if (error != null) {
                    Result.failure(error)
                } else {
                    val histories = all.map { it.getOrThrow() }
                    Result.success(
                        CachedClubResults(
                            histories.flatMap { it.results },
                            histories.mapNotNull { it.staleSince }.minOrNull(),
                        ),
                    )
                }
                stats to recent
            }
            ensureActive()
            updateState {
                copy(
                    comparisonResults = comparisonResults + (key to result),
                    comparisonRecentResults = comparisonRecentResults + (key to recentResults),
                    comparisonLoadingKeys = comparisonLoadingKeys - key,
                )
            }
        }
    }

    private fun cancelComparison() {
        comparisonJobs.values.forEach(Job::cancel)
        comparisonJobs.clear()
        updateState { copy(comparisonResults = emptyMap(), comparisonRecentResults = emptyMap(), comparisonLoadingKeys = emptySet()) }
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
                    loadMatchNotifications()
                    val query = state.query.trim()
                    if (query.length >= 3) {
                        repository.searchClubs(query)
                            .also { ensureActive() }
                            .onSuccess { clubs -> updateState { copy(clubs = clubs.map { it.toClubDefinition() }, error = null) } }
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
                    updateState { copy(clubs = clubs.map { it.toClubDefinition() }, isLoading = false) }
                }
                .onFailure { error ->
                    updateState {
                        copy(isLoading = false, error = error)
                    }
                }
        }
    }

    fun cancelRequests() {
        cancelComparison()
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
            }
            .onFailure { updateState { copy(favoritesError = it) } }
    }

    private fun loadMatchNotifications() {
        if (!state.matchNotificationsAvailable) return
        val block = matchNotificationsRequest { matchSubscriptionsRepository.load() }
        viewModelScope.launch(block = block)
    }

    private fun setMatchNotifications(
        club: ClubDefinition,
        enabled: Boolean,
    ) {
        if (!state.matchNotificationsAvailable) return
        launchAction(matchNotificationsRequest { matchSubscriptionsRepository.setEnabled(club, enabled) })
    }

    /** Requests run one after the other, so an older answer never replaces the result of a newer change. */
    private fun matchNotificationsRequest(request: suspend () -> Result<List<FavoriteMatchSubscription>>): suspend CoroutineScope.() -> Unit {
        pendingMatchNotificationRequests++
        updateState { copy(isSyncingMatchNotifications = true, matchNotificationsError = null) }
        return {
            try {
                matchNotificationsMutex.withLock {
                    val result = request()
                    ensureActive()
                    result
                        .onSuccess { updateState { copy(matchSubscriptions = it, matchNotificationsError = null) } }
                        .onFailure { error ->
                            // A change can fail because another device was faster, so show what the server has now.
                            val current = matchSubscriptionsRepository.load().getOrNull()
                            updateState { copy(matchSubscriptions = current ?: matchSubscriptions, matchNotificationsError = error) }
                        }
                }
            } finally {
                if (--pendingMatchNotificationRequests == 0) updateState { copy(isSyncingMatchNotifications = false) }
            }
        }
    }
}

private fun DomainClubDefinition.toClubDefinition() = ClubDefinition(
    key = key,
    eaClubId = eaClubId,
    platform = platform,
    displayName = displayName,
)
