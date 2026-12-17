package com.example.clubsrating.feature.clubstats.presentation.search

import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.AnalyticsRecorder
import com.example.clubsrating.analytics.FeatureAnalyticsEvent
import com.example.clubsrating.auth.LoginSession
import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.config.ActiveClub
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import com.example.clubsrating.demo.DemoTeam
import com.example.clubsrating.domain.model.config.DomainClubDefinition
import com.example.clubsrating.feature.clubstats.data.repository.SettingsRecentClubsRepository
import com.example.clubsrating.feature.clubstats.domain.model.CachedClubResults
import com.example.clubsrating.feature.clubstats.domain.model.ClubDivision
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchResult
import com.example.clubsrating.feature.clubstats.domain.model.ClubPlayerStats
import com.example.clubsrating.feature.clubstats.domain.model.ClubSearchSummary
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import com.example.clubsrating.feature.clubstats.domain.model.FavoriteMatchSubscription
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType
import com.example.clubsrating.feature.clubstats.domain.model.RecentPlayerMatchStats
import com.example.clubsrating.feature.clubstats.domain.model.RecentPlayerMatchStatsResult
import com.example.clubsrating.feature.clubstats.domain.policy.MatchSubscriptionPolicy
import com.example.clubsrating.feature.clubstats.domain.repository.ClubStatsRepository
import com.example.clubsrating.feature.clubstats.domain.repository.FavoriteMatchSubscriptionsRepository
import com.example.clubsrating.feature.clubstats.domain.repository.PlayerMatchHistoryRepository
import com.example.clubsrating.feature.clubstats.domain.usecase.LoadRecentPlayerMatchStatsUseCase
import com.example.clubsrating.feature.clubstats.presentation.ClubTopPerformerFilter
import com.example.clubsrating.feature.clubstats.presentation.buildTopPerformerItems
import com.example.clubsrating.feature.clubstats.presentation.components.RecentMatchStatMetric
import com.example.clubsrating.feature.clubstats.presentation.details.ClubDetailsEvent
import com.example.clubsrating.feature.clubstats.presentation.details.ClubDetailsViewModel
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ClubBrowsingViewModelTest {
    private val club = ClubDefinition("external", "900", "common-gen4", "External FC")

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun favoriteAndNotificationActionsTrackOnlyTheirEnabledState() = runTest {
        val recorder = AnalyticsRecorder()
        val viewModel = searchViewModel(FakeRepository())
        try {
            viewModel.onEvent(ClubSearchEvent.ToggleFavorite(club))
            viewModel.onEvent(ClubSearchEvent.ToggleFavorite(club))
            viewModel.onEvent(ClubSearchEvent.SetMatchNotifications(club, true))
            viewModel.onEvent(ClubSearchEvent.ClearHistory)
            assertEquals(
                listOf<Pair<String, Map<String, Any>?>>(
                    FeatureAnalyticsEvent.FAVORITE_TOGGLED.value to mapOf("enabled" to true),
                    FeatureAnalyticsEvent.FAVORITE_TOGGLED.value to mapOf("enabled" to false),
                    FeatureAnalyticsEvent.MATCH_NOTIFICATIONS_TOGGLED.value to mapOf("enabled" to true),
                    FeatureAnalyticsEvent.HISTORY_CLEARED.value to null,
                ),
                recorder.events,
            )
        } finally {
            viewModel.cancelRequests()
            recorder.restore()
        }
    }

    @Test
    fun clubDetailsTracksOnlyFilterChangesAndNotPlayerNames() = runTest {
        val recorder = AnalyticsRecorder()
        val viewModel = ClubDetailsViewModel(club, FakeRepository(), emptyRecentPlayerMatchStatsUseCase())
        try {
            viewModel.onEvent(ClubDetailsEvent.ChangeMatchType(ProClubMatchType.LEAGUE))
            viewModel.onEvent(ClubDetailsEvent.ChangeMatchType(ProClubMatchType.PLAYOFFS))
            viewModel.onEvent(ClubDetailsEvent.ChangeFilter(ClubTopPerformerFilter.SCORER))
            viewModel.onEvent(ClubDetailsEvent.ChangeFilter(ClubTopPerformerFilter.ASSIST))
            viewModel.onEvent(ClubDetailsEvent.OpenTopPerformerMatchStats("private player"))
            assertEquals(
                listOf<Pair<String, Map<String, Any>?>>(
                    FeatureAnalyticsEvent.CLUB_FILTER_CHANGED.value to
                        mapOf("source" to "club_details", "filter" to "match_type", "value" to "playoffs"),
                    FeatureAnalyticsEvent.CLUB_FILTER_CHANGED.value to
                        mapOf("source" to "club_details", "filter" to "top_performer", "value" to "assist"),
                    FeatureAnalyticsEvent.CLUB_PLAYER_DETAIL_OPENED.value to mapOf("source" to "club_details"),
                ),
                recorder.events,
            )
        } finally {
            viewModel.cancelRequests()
            recorder.restore()
        }
    }

    @Test
    fun demoFavoritesDoNotOfferResultNotifications() = runTest {
        val previousSession = LoginSessionStore.currentSession
        val wasDemoEnabled = DemoTeam.enabled
        try {
            DemoTeam.enabled = true
            LoginSessionStore.currentSession = LoginSession(DemoTeam.HOST, true, DemoTeam.club.key)
            val viewModel = searchViewModel(FakeRepository())
            viewModel.onEvent(ClubSearchEvent.ToggleFavorite(club))
            advanceUntilIdle()
            assertFalse(viewModel.state.matchNotificationsAvailable)
            assertNull(viewModel.state.notificationPromptClub)
            assertEquals(
                listOf(club) + DemoTeam.opponents.take(2).map { it.club },
                viewModel.state.favoriteClubs,
            )
            viewModel.cancelRequests()
        } finally {
            LoginSessionStore.currentSession = previousSession
            DemoTeam.enabled = wasDemoEnabled
        }
    }

    @Test
    fun demoHistoryLoadsSeededFavoritesAndRecentClubsWithoutEnablingNotifications() = runTest {
        val previousSession = LoginSessionStore.currentSession
        val wasDemoEnabled = DemoTeam.enabled
        try {
            DemoTeam.enabled = true
            LoginSessionStore.currentSession = LoginSession(DemoTeam.HOST, true, DemoTeam.club.key)
            val viewModel = ClubSearchViewModel(
                FakeRepository(),
                SettingsRecentClubsRepository(MapSettings()),
                FakeSubscriptions(),
            )

            viewModel.onEvent(ClubSearchEvent.LoadHistory)
            advanceUntilIdle()

            assertEquals(DemoTeam.opponents.take(2).map { it.club }, viewModel.state.favoriteClubs)
            assertEquals(listOf(DemoTeam.opponents[2].club, DemoTeam.club), viewModel.state.recentClubs)
            assertFalse(viewModel.state.matchNotificationsAvailable)
            assertTrue(viewModel.state.matchNotificationKeys.isEmpty())
            viewModel.cancelRequests()
        } finally {
            LoginSessionStore.currentSession = previousSession
            DemoTeam.enabled = wasDemoEnabled
        }
    }

    @Test
    fun searchRequiresThreeTrimmedCharactersAndDebouncesFor400Milliseconds() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            val repository = FakeRepository()
            val viewModel = searchViewModel(repository)
            viewModel.onEvent(ClubSearchEvent.UpdateQuery("  ab "))
            advanceUntilIdle()
            assertTrue(repository.queries.isEmpty())
            assertTrue(recorder.events.isEmpty())
            assertFalse(viewModel.state.isLoading)

            viewModel.onEvent(ClubSearchEvent.UpdateQuery("abc"))
            advanceTimeBy(200.milliseconds)
            viewModel.onEvent(ClubSearchEvent.UpdateQuery(" abcd "))
            advanceTimeBy(399.milliseconds)
            runCurrent()
            assertTrue(repository.queries.isEmpty())
            assertTrue(viewModel.state.isLoading)
            advanceTimeBy(1.milliseconds)
            runCurrent()
            assertEquals(listOf("abcd"), repository.queries)
            assertEquals(listOf(FeatureAnalyticsEvent.CLUB_SEARCH_EXECUTED.value), recorder.events.map { it.first })
            assertNull(recorder.events.single().second)
            assertFalse(viewModel.state.isLoading)
            viewModel.cancelRequests()
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun obsoleteResponsesCannotReplaceNewerResultsEvenWhenRepositoryIgnoresCancellation() = runTest {
        val repository = FakeRepository().apply {
            search = { query ->
                if (query == "old") withContext(NonCancellable) { delay(2_000.milliseconds) }
                Result.success(listOf(club.copy(displayName = query).toDomainClubDefinition()))
            }
        }
        val viewModel = searchViewModel(repository)
        viewModel.onEvent(ClubSearchEvent.UpdateQuery("old"))
        advanceTimeBy(400.milliseconds)
        runCurrent()
        viewModel.onEvent(ClubSearchEvent.UpdateQuery("new"))
        advanceTimeBy(400.milliseconds)
        runCurrent()
        assertEquals("new", viewModel.state.clubs.single().displayName)
        advanceUntilIdle()
        assertEquals("new", viewModel.state.clubs.single().displayName)
        assertNull(viewModel.state.error)
        viewModel.cancelRequests()
    }

    @Test
    fun clearingSearchCancelsPendingWorkAndDoesNotRestoreOldResults() = runTest {
        val repository = FakeRepository().apply {
            search = {
                withContext(NonCancellable) { delay(2_000.milliseconds) }
                Result.success(listOf(club.toDomainClubDefinition()))
            }
        }
        val viewModel = searchViewModel(repository)
        viewModel.onEvent(ClubSearchEvent.UpdateQuery("old"))
        advanceTimeBy(400.milliseconds)
        runCurrent()
        viewModel.onEvent(ClubSearchEvent.UpdateQuery(""))
        advanceUntilIdle()
        assertEquals(ClubSearchViewState(), viewModel.state)
        viewModel.cancelRequests()
    }

    @Test
    fun failedSearchIsDistinctFromEmptyResultsAndCanBeRetriedImmediately() = runTest {
        val repository = FakeRepository().apply { search = { Result.failure(IllegalStateException("EA 403")) } }
        val viewModel = searchViewModel(repository)
        viewModel.onEvent(ClubSearchEvent.UpdateQuery("team"))
        advanceUntilIdle()
        assertEquals("EA 403", viewModel.state.error?.message)
        assertFalse(viewModel.state.isLoading)

        repository.search = { Result.success(emptyList()) }
        viewModel.onEvent(ClubSearchEvent.Retry)
        runCurrent()
        assertEquals(listOf("team", "team"), repository.queries)
        assertNull(viewModel.state.error)
        assertTrue(viewModel.state.clubs.isEmpty())
        assertFalse(viewModel.state.isLoading)
        viewModel.cancelRequests()
    }

    @Test
    fun visibleClubSummaryIsCachedByPlatformAndIdAndCanBeRetried() = runTest {
        val repository = FakeRepository()
        val viewModel = searchViewModel(repository)
        val otherPlatform = club.copy(platform = "common-gen5")
        repository.summary = { target ->
            if (target == club && repository.summaryRequests.count { it == club } == 1) {
                Result.failure(IllegalStateException("EA 403"))
            } else {
                Result.success(ClubSearchSummary(ClubDivision.DIVISION_2, ClubDivision.ELITE, 60, leaderboardRank = 79))
            }
        }
        viewModel.onEvent(ClubSearchEvent.LoadClubSummary(club))
        viewModel.onEvent(ClubSearchEvent.LoadClubSummary(club))
        advanceUntilIdle()
        assertEquals(listOf(club), repository.summaryRequests)
        assertEquals("EA 403", viewModel.state.summaries[club.platform to club.eaClubId]?.exceptionOrNull()?.message)

        viewModel.onEvent(ClubSearchEvent.LoadClubSummary(club, retry = true))
        viewModel.onEvent(ClubSearchEvent.LoadClubSummary(otherPlatform))
        advanceUntilIdle()
        assertEquals(listOf(club, club, otherPlatform), repository.summaryRequests)
        assertEquals(60, viewModel.state.summaries[club.platform to club.eaClubId]?.getOrNull()?.winRatePercent)
        assertEquals(79, viewModel.state.summaries[club.platform to club.eaClubId]?.getOrNull()?.leaderboardRank)
        assertEquals(ClubDivision.ELITE, viewModel.state.summaries[otherPlatform.platform to otherPlatform.eaClubId]?.getOrNull()?.bestDivision)
        assertTrue(repository.statsRequests.isEmpty())
        viewModel.cancelRequests()
    }

    @Test
    fun changingQueryReusesInFlightSummaryForTheSameClub() = runTest {
        val repository = FakeRepository().apply {
            summary = {
                withContext(NonCancellable) { delay(2_000.milliseconds) }
                Result.success(ClubSearchSummary(ClubDivision.ELITE, ClubDivision.ELITE, 50))
            }
        }
        val viewModel = searchViewModel(repository)
        viewModel.onEvent(ClubSearchEvent.UpdateQuery("old"))
        viewModel.onEvent(ClubSearchEvent.LoadClubSummary(club))
        runCurrent()
        viewModel.onEvent(ClubSearchEvent.UpdateQuery("new"))
        advanceUntilIdle()
        assertTrue(viewModel.state.loadingSummaryKeys.isEmpty())
        assertEquals(50, viewModel.state.summaries[club.platform to club.eaClubId]?.getOrNull()?.winRatePercent)
        viewModel.onEvent(ClubSearchEvent.LoadClubSummary(club))
        advanceUntilIdle()
        assertEquals(listOf(club), repository.summaryRequests)
        viewModel.cancelRequests()
    }

    @Test
    fun favoritingAClubKeepsItAfterHistoryIsClearedAndDoesNotChangeSearchResults() = runTest {
        val repository = FakeRepository().apply { search = { Result.success(listOf(club.toDomainClubDefinition())) } }
        val viewModel = ClubSearchViewModel(repository, SettingsRecentClubsRepository(MapSettings()), FakeSubscriptions())
        viewModel.onEvent(ClubSearchEvent.LoadHistory)
        viewModel.onEvent(ClubSearchEvent.UpdateQuery("External"))
        advanceUntilIdle()
        viewModel.onEvent(ClubSearchEvent.ToggleFavorite(club))
        viewModel.onEvent(ClubSearchEvent.ViewClub(club))
        viewModel.onEvent(ClubSearchEvent.ClearHistory)

        assertEquals(listOf(club), viewModel.state.clubs)
        assertTrue(viewModel.state.recentClubs.isEmpty())
        assertEquals(listOf(club), viewModel.state.favoriteClubs)
        assertNull(viewModel.state.favoritesError)
        viewModel.onEvent(ClubSearchEvent.LoadHistory)
        assertEquals(listOf(club), viewModel.state.favoriteClubs)
        viewModel.onEvent(ClubSearchEvent.ToggleFavorite(club))
        assertTrue(viewModel.state.favoriteClubs.isEmpty())
        viewModel.cancelRequests()
    }

    @Test
    fun favoritingDoesNotEvictUnrelatedHistory() = runTest {
        val saved = SettingsRecentClubsRepository(MapSettings())
        val clubs = (1..6).map { club.copy(eaClubId = "$it") }
        clubs.take(5).forEach { saved.record(it).getOrThrow() }
        val viewModel = ClubSearchViewModel(FakeRepository(), saved, FakeSubscriptions())
        viewModel.onEvent(ClubSearchEvent.LoadHistory)
        viewModel.onEvent(ClubSearchEvent.ToggleFavorite(clubs[5]))
        assertEquals(listOf("5", "4", "3", "2", "1"), viewModel.state.recentClubs.map { it.eaClubId })
        assertEquals(listOf("6"), viewModel.state.favoriteClubs.map { it.eaClubId })
        viewModel.onEvent(ClubSearchEvent.ToggleFavorite(clubs[5]))
        assertEquals(listOf("5", "4", "3", "2", "1"), viewModel.state.recentClubs.map { it.eaClubId })
        assertTrue(viewModel.state.favoriteClubs.isEmpty())
        viewModel.onEvent(ClubSearchEvent.LoadHistory)
        assertEquals(listOf("5", "4", "3", "2", "1"), viewModel.state.recentClubs.map { it.eaClubId })
        viewModel.cancelRequests()
    }

    @Test
    fun comparisonAnalyticsTracksOpeningAndValidStartsWithoutClubData() = runTest {
        val recorder = AnalyticsRecorder()
        val viewModel = searchViewModel(FakeRepository())
        try {
            val clubs = (1..2).map { club.copy(eaClubId = "$it") }
            clubs.forEach { viewModel.onEvent(ClubSearchEvent.ToggleFavorite(it)) }
            recorder.events.clear()
            viewModel.onEvent(ClubSearchEvent.StartComparison)
            viewModel.onEvent(ClubSearchEvent.OpenComparison)
            viewModel.onEvent(ClubSearchEvent.StartComparison)
            clubs.forEach { viewModel.onEvent(ClubSearchEvent.ToggleComparisonClub(it)) }
            viewModel.onEvent(ClubSearchEvent.StartComparison)
            viewModel.onEvent(ClubSearchEvent.StartComparison)
            viewModel.onEvent(ClubSearchEvent.RetryComparisonClub(clubs[0]))
            assertEquals(
                listOf<Pair<String, Map<String, Any>?>>(
                    FeatureAnalyticsEvent.CLUB_COMPARISON_OPENED.value to null,
                    FeatureAnalyticsEvent.CLUB_COMPARISON_STARTED.value to null,
                ),
                recorder.events,
            )
            viewModel.onEvent(ClubSearchEvent.EditComparison)
            recorder.events.clear()
            AnalyticsManager.setTrackingEnabled(false)
            viewModel.onEvent(ClubSearchEvent.StartComparison)
            viewModel.onEvent(ClubSearchEvent.CloseComparison)
            viewModel.onEvent(ClubSearchEvent.OpenComparison)
            assertTrue(recorder.events.isEmpty())
        } finally {
            viewModel.cancelRequests()
            recorder.restore()
        }
    }

    @Test
    fun comparisonSelectsTwoFavoritesAndRetriesEachClubIndependently() = runTest {
        val repository = FakeRepository()
        val viewModel = searchViewModel(repository)
        val clubs = (1..3).map { club.copy(eaClubId = "$it") }
        clubs.forEach { viewModel.onEvent(ClubSearchEvent.ToggleFavorite(it)) }
        repository.stats = { target, _ ->
            if (target == clubs[1]) Result.failure(IllegalStateException("EA 403")) else Result.success(statsFor(target))
        }
        viewModel.onEvent(ClubSearchEvent.OpenComparison)
        clubs.forEach { viewModel.onEvent(ClubSearchEvent.ToggleComparisonClub(it)) }
        assertEquals(clubs.take(2), viewModel.state.comparisonClubs)
        viewModel.onEvent(ClubSearchEvent.StartComparison)
        advanceUntilIdle()
        val firstKey = ClubDefinition.eaSearchKey(clubs[0].platform, clubs[0].eaClubId)
        val secondKey = ClubDefinition.eaSearchKey(clubs[1].platform, clubs[1].eaClubId)
        assertTrue(viewModel.state.comparisonResults.getValue(firstKey).isSuccess)
        assertEquals("EA 403", viewModel.state.comparisonResults.getValue(secondKey).exceptionOrNull()?.message)
        assertTrue(viewModel.state.comparisonLoadingKeys.isEmpty())
        repository.stats = { target, _ -> Result.success(statsFor(target)) }
        viewModel.onEvent(ClubSearchEvent.RetryComparisonClub(clubs[1]))
        advanceUntilIdle()
        assertTrue(viewModel.state.comparisonResults.getValue(secondKey).isSuccess)
        assertEquals(listOf(clubs[0], clubs[1], clubs[1]), repository.statsRequests.map { it.first })
        viewModel.onEvent(ClubSearchEvent.CloseComparison)
        assertFalse(viewModel.state.showComparison)
        assertTrue(viewModel.state.comparisonResults.isEmpty())
        viewModel.cancelRequests()
    }

    @Test
    fun cancelledComparisonDoesNotPublishLateResults() = runTest {
        val repository = FakeRepository().apply {
            stats = { target, _ ->
                withContext(NonCancellable) { delay(1_000.milliseconds) }
                Result.success(statsFor(target))
            }
        }
        val viewModel = searchViewModel(repository)
        val clubs = (1..2).map { club.copy(eaClubId = "$it") }
        clubs.forEach { viewModel.onEvent(ClubSearchEvent.ToggleFavorite(it)) }
        viewModel.onEvent(ClubSearchEvent.OpenComparison)
        clubs.forEach { viewModel.onEvent(ClubSearchEvent.ToggleComparisonClub(it)) }
        viewModel.onEvent(ClubSearchEvent.StartComparison)
        runCurrent()
        viewModel.onEvent(ClubSearchEvent.CloseComparison)
        advanceUntilIdle()
        assertTrue(viewModel.state.comparisonResults.isEmpty())
        assertTrue(viewModel.state.comparisonRecentResults.isEmpty())
        assertTrue(viewModel.state.comparisonLoadingKeys.isEmpty())
        viewModel.cancelRequests()
    }

    @Test
    fun comparisonLoadsAllMatchTypesAndRetriesUnavailableHistory() = runTest {
        val timestamp = Instant.parse("2026-01-01T10:00:00Z")
        val repository = FakeRepository().apply {
            stats = { target, _ -> Result.success(statsFor(target).copy(recentResults = listOf(match("league")))) }
            fallbackResults = { _, type ->
                if (type == ProClubMatchType.PLAYOFFS) {
                    Result.failure(IllegalStateException("History unavailable"))
                } else {
                    Result.success(CachedClubResults(listOf(match("friendly")), timestamp))
                }
            }
        }
        val viewModel = searchViewModel(repository)
        val clubs = (1..2).map { club.copy(eaClubId = "$it") }
        clubs.forEach { viewModel.onEvent(ClubSearchEvent.ToggleFavorite(it)) }
        viewModel.onEvent(ClubSearchEvent.OpenComparison)
        clubs.forEach { viewModel.onEvent(ClubSearchEvent.ToggleComparisonClub(it)) }
        viewModel.onEvent(ClubSearchEvent.StartComparison)
        advanceUntilIdle()
        val key = ClubDefinition.eaSearchKey(clubs[0].platform, clubs[0].eaClubId)
        assertTrue(viewModel.state.comparisonResults.getValue(key).isSuccess)
        assertEquals("History unavailable", viewModel.state.comparisonRecentResults.getValue(key).exceptionOrNull()?.message)
        repository.fallbackResults = { _, type -> Result.success(CachedClubResults(listOf(match(type.apiValue)), timestamp)) }
        viewModel.onEvent(ClubSearchEvent.RetryComparisonClub(clubs[0]))
        advanceUntilIdle()
        val results = viewModel.state.comparisonRecentResults.getValue(key).getOrThrow()
        assertEquals(
            setOf("league", ProClubMatchType.PLAYOFFS.apiValue, ProClubMatchType.FRIENDLIES.apiValue),
            results.results.mapNotNull { it.matchId }.toSet(),
        )
        assertEquals(timestamp, results.staleSince)
        repository.stats = { target, _ -> Result.success(statsFor(target).copy(recentResultsError = "League unavailable")) }
        viewModel.onEvent(ClubSearchEvent.RetryComparisonClub(clubs[0]))
        advanceUntilIdle()
        assertEquals("League unavailable", viewModel.state.comparisonRecentResults.getValue(key).exceptionOrNull()?.message)
        viewModel.onEvent(ClubSearchEvent.CloseComparison)
        assertTrue(viewModel.state.comparisonRecentResults.isEmpty())
        viewModel.cancelRequests()
    }

    @Test
    fun staleWarningsFollowSearchSummariesAndSelectedMatchType() = runTest {
        val fetchedAt = Instant.parse("2026-01-01T10:00:00Z")
        val repository = FakeRepository().apply {
            summary = { Result.success(ClubSearchSummary(null, null, null, staleSince = fetchedAt)) }
            fallbackResults = { _, _ -> Result.success(CachedClubResults(listOf(match("1")), fetchedAt)) }
        }
        val search = searchViewModel(repository)
        search.onEvent(ClubSearchEvent.LoadClubSummary(club))
        val details = ClubDetailsViewModel(club, repository, emptyRecentPlayerMatchStatsUseCase())
        advanceUntilIdle()
        assertEquals(fetchedAt, search.state.summaries[club.platform to club.eaClubId]?.getOrThrow()?.staleSince)

        details.onEvent(ClubDetailsEvent.ChangeMatchType(ProClubMatchType.FRIENDLIES))
        advanceUntilIdle()
        assertEquals(fetchedAt, details.state.stats?.staleResultsSince)
        assertEquals("1", details.state.stats?.recentResults?.single()?.matchId)
        repository.fallbackResults = { _, _ -> Result.success(CachedClubResults(listOf(match("2")))) }
        details.onEvent(ClubDetailsEvent.ChangeMatchType(ProClubMatchType.PLAYOFFS))
        advanceUntilIdle()
        assertNull(details.state.stats?.staleResultsSince)
        assertEquals("2", details.state.stats?.recentResults?.single()?.matchId)
        details.cancelRequests()
        search.cancelRequests()
    }

    @Test
    fun refreshingReloadsSearchFavoritesAndVisibleSummaries() = runTest {
        val settings = MapSettings()
        val recentClubsRepository = SettingsRecentClubsRepository(settings)
        recentClubsRepository.toggleFavorite(club)
        var summaryVersion = 0
        val repository =
            FakeRepository().apply {
                search = { Result.success(listOf(club.toDomainClubDefinition())) }
                summary = {
                    summaryVersion++
                    Result.success(
                        ClubSearchSummary(
                            ClubDivision.DIVISION_2,
                            ClubDivision.ELITE,
                            summaryVersion * 10,
                            totalMatches = summaryVersion * 10,
                        ),
                    )
                }
            }
        val viewModel = ClubSearchViewModel(repository, recentClubsRepository, FakeSubscriptions())
        viewModel.onEvent(ClubSearchEvent.LoadHistory)
        viewModel.onEvent(ClubSearchEvent.UpdateQuery("External"))
        advanceUntilIdle()
        viewModel.onEvent(ClubSearchEvent.LoadClubSummary(club))
        advanceUntilIdle()
        assertEquals(10, viewModel.state.summaries[club.platform to club.eaClubId]?.getOrNull()?.winRatePercent)

        val additionalFavorite = club.copy(eaClubId = "901", displayName = "New favorite")
        recentClubsRepository.toggleFavorite(additionalFavorite)
        repository.search = {
            withContext(NonCancellable) { delay(1_000.milliseconds) }
            Result.success(listOf(club.copy(displayName = "Updated FC").toDomainClubDefinition()))
        }
        viewModel.onEvent(ClubSearchEvent.Refresh)
        runCurrent()
        assertTrue(viewModel.state.isRefreshing)
        advanceUntilIdle()

        assertFalse(viewModel.state.isRefreshing)
        assertEquals(listOf("External", "External"), repository.queries)
        assertEquals("Updated FC", viewModel.state.clubs.single().displayName)
        assertEquals(setOf(club, additionalFavorite), viewModel.state.favoriteClubs.toSet())
        assertEquals(20, viewModel.state.summaries[club.platform to club.eaClubId]?.getOrNull()?.winRatePercent)
        assertEquals(20, viewModel.state.summaries[club.platform to club.eaClubId]?.getOrNull()?.totalMatches)
        assertEquals(2, repository.summaryRequests.count { it.eaClubId == club.eaClubId })
        viewModel.cancelRequests()
    }

    @Test
    fun browsingDetailsKeepsSearchResultsAndNeverSwitchesTheActiveClub() = runTest {
        val originalClub = ActiveClub.current
        val repository = FakeRepository().apply { search = { Result.success(listOf(club.toDomainClubDefinition())) } }
        val searchViewModel = searchViewModel(repository)
        searchViewModel.onEvent(ClubSearchEvent.UpdateQuery("External"))
        advanceUntilIdle()
        val searchState = searchViewModel.state
        val detailsViewModel = ClubDetailsViewModel(searchState.clubs.single(), repository, emptyRecentPlayerMatchStatsUseCase())
        advanceUntilIdle()
        assertEquals(listOf(club to ProClubMatchType.LEAGUE), repository.statsRequests)
        assertEquals(club.displayName, detailsViewModel.state.stats?.clubName)
        detailsViewModel.cancelRequests()
        assertEquals(searchState, searchViewModel.state)
        assertEquals(originalClub, ActiveClub.current)
        searchViewModel.cancelRequests()
    }

    @Test
    fun refreshPreservesFiltersAndExistingDataOnFailure() = runTest {
        val repository = FakeRepository()
        val viewModel = ClubDetailsViewModel(club, repository, emptyRecentPlayerMatchStatsUseCase())
        advanceUntilIdle()
        viewModel.onEvent(ClubDetailsEvent.ChangeMatchType(ProClubMatchType.FRIENDLIES))
        viewModel.onEvent(ClubDetailsEvent.ChangeFilter(ClubTopPerformerFilter.ASSIST))
        advanceUntilIdle()
        val previousStats = viewModel.state.stats
        repository.stats = { _, _ ->
            delay(1_000.milliseconds)
            Result.failure(AppFailureException(AppError.EA_UNAVAILABLE, "EA unavailable"))
        }
        viewModel.onEvent(ClubDetailsEvent.Refresh)
        viewModel.onEvent(ClubDetailsEvent.Refresh)
        runCurrent()
        assertTrue(viewModel.state.isLoading)
        assertEquals(previousStats, viewModel.state.stats)
        advanceUntilIdle()
        assertEquals(2, repository.statsRequests.size)
        assertEquals(club to ProClubMatchType.FRIENDLIES, repository.statsRequests.last())
        assertEquals(previousStats, viewModel.state.stats)
        assertEquals(ClubTopPerformerFilter.ASSIST, viewModel.state.selectedFilter)
        assertEquals(AppError.EA_UNAVAILABLE, viewModel.state.error)
        assertFalse(viewModel.state.isLoading)
        viewModel.cancelRequests()
    }

    @Test
    fun olderFullRefreshCannotOverwriteResultsAfterSwitchingAwayAndBack() = runTest {
        val repository = FakeRepository()
        val viewModel = ClubDetailsViewModel(club, repository, emptyRecentPlayerMatchStatsUseCase())
        advanceUntilIdle()
        repository.stats = { target, _ ->
            delay(2_000.milliseconds)
            Result.success(statsFor(target).copy(recentResults = listOf(match("outdated"))))
        }
        repository.results = { _, type ->
            Result.success(listOf(match(type.apiValue)))
        }
        viewModel.onEvent(ClubDetailsEvent.Refresh)
        runCurrent()
        viewModel.onEvent(ClubDetailsEvent.ChangeMatchType(ProClubMatchType.FRIENDLIES))
        runCurrent()
        viewModel.onEvent(ClubDetailsEvent.ChangeMatchType(ProClubMatchType.LEAGUE))
        runCurrent()
        advanceUntilIdle()
        assertEquals("leagueMatch", viewModel.state.stats?.recentResults?.single()?.matchId)
        assertFalse(viewModel.state.isLoadingResults)
        viewModel.cancelRequests()
    }

    @Test
    fun obsoleteMatchResponsesCannotOverwriteNewFilterResults() = runTest {
        val repository = FakeRepository().apply {
            results = { _, type ->
                if (type == ProClubMatchType.PLAYOFFS) withContext(NonCancellable) { delay(2_000.milliseconds) }
                Result.success(listOf(match(type.apiValue)))
            }
        }
        val viewModel = ClubDetailsViewModel(club, repository, emptyRecentPlayerMatchStatsUseCase())
        advanceUntilIdle()
        viewModel.onEvent(ClubDetailsEvent.ChangeMatchType(ProClubMatchType.PLAYOFFS))
        runCurrent()
        viewModel.onEvent(ClubDetailsEvent.ChangeMatchType(ProClubMatchType.FRIENDLIES))
        advanceUntilIdle()
        assertEquals(ProClubMatchType.FRIENDLIES, viewModel.state.selectedMatchType)
        assertEquals("friendlyMatch", viewModel.state.stats?.recentResults?.single()?.matchId)
        assertTrue(repository.resultsRequests.all { it.first == club })
        viewModel.cancelRequests()
    }

    @Test
    fun failedMatchFilterDoesNotShowPreviousFilterMatchesAsCurrent() = runTest {
        val repository = FakeRepository().apply {
            results = { _, _ -> Result.failure(IllegalStateException("HTTP 403")) }
        }
        val viewModel = ClubDetailsViewModel(club, repository, emptyRecentPlayerMatchStatsUseCase())
        advanceUntilIdle()
        viewModel.onEvent(ClubDetailsEvent.ChangeMatchType(ProClubMatchType.PLAYOFFS))
        advanceUntilIdle()
        assertTrue(assertNotNull(viewModel.state.stats).recentResults.isEmpty())
        assertEquals("HTTP 403", viewModel.state.stats?.recentResultsError)
        assertFalse(viewModel.state.isLoadingResults)
        viewModel.cancelRequests()
    }

    @Test
    fun closingDetailsCancelsItsRequest() = runTest {
        var cancelled = false
        val repository = FakeRepository().apply {
            stats = { target, _ ->
                try {
                    delay(10_000.milliseconds)
                    Result.success(statsFor(target))
                } finally {
                    cancelled = true
                }
            }
        }
        val viewModel = ClubDetailsViewModel(club, repository, emptyRecentPlayerMatchStatsUseCase())
        runCurrent()
        viewModel.cancelRequests()
        runCurrent()
        assertTrue(cancelled)
        assertNull(viewModel.state.stats)
    }

    @Test
    fun sharedTopPerformersAreRankedAndFilteredForEachMetric() {
        val stats = statsFor(club).copy(
            playerStats = listOf(
                ClubPlayerStats("Zed", 10, 2, 5, 90, tackleSuccessRate = 0),
                ClubPlayerStats("Amy", 10, 2, 0, 80, tackleSuccessRate = 67),
                ClubPlayerStats("Ben", 10, 0, 6, 0),
            ),
        )
        assertEquals(listOf("Amy", "Zed"), buildTopPerformerItems(stats, ClubTopPerformerFilter.SCORER).map { it.playerName })
        assertEquals(listOf("Ben", "Zed"), buildTopPerformerItems(stats, ClubTopPerformerFilter.ASSIST).map { it.playerName })
        assertEquals(listOf(90, 80), buildTopPerformerItems(stats, ClubTopPerformerFilter.PASS).map { it.value })
        assertEquals(listOf("Amy", "Zed"), buildTopPerformerItems(stats, ClubTopPerformerFilter.TACKLE).map { it.playerName })
        assertEquals(listOf(67, 0), buildTopPerformerItems(stats, ClubTopPerformerFilter.TACKLE).map { it.value })
    }

    @Test
    fun performerDialogLoadsAndFiltersMatchStatsForTheSearchedClub() = runTest {
        val requestedClubs = mutableListOf<Pair<ClubDefinition, String>>()
        val useCase = LoadRecentPlayerMatchStatsUseCase(
            object : PlayerMatchHistoryRepository {
                override suspend fun loadRecentMatches(playerName: String): RecentPlayerMatchStatsResult =
                    error("Searched-club stats must not use the active club history")

                override suspend fun loadRecentMatches(
                    club: ClubDefinition,
                    playerName: String,
                ): RecentPlayerMatchStatsResult {
                    requestedClubs += club to playerName
                    return RecentPlayerMatchStatsResult(
                        matches = listOf(
                            RecentPlayerMatchStats(null, 2, 1, 90, 2.0, tackleSuccessRate = 67, interceptions = 3),
                            RecentPlayerMatchStats(null, 1, 3, 80, 1.0, tackleSuccessRate = 0, interceptions = 0),
                        ),
                        errors = emptyList(),
                    )
                }
            },
        )
        val viewModel = ClubDetailsViewModel(club, FakeRepository(), useCase)
        advanceUntilIdle()

        viewModel.onEvent(ClubDetailsEvent.OpenTopPerformerMatchStats(" Amy "))
        advanceUntilIdle()

        assertEquals(listOf(club to "Amy"), requestedClubs)
        val dialog = assertNotNull(viewModel.state.selectedTopPerformerMatchStats)
        assertFalse(dialog.isLoading)
        assertEquals(listOf(1.0, 2.0), dialog.chartState.values)

        viewModel.onEvent(ClubDetailsEvent.SelectTopPerformerMatchStatMetric(RecentMatchStatMetric.ASSISTS))
        assertEquals(RecentMatchStatMetric.ASSISTS, viewModel.state.selectedTopPerformerMatchStats?.chartState?.selectedMetric)
        assertEquals(listOf(3.0, 1.0), viewModel.state.selectedTopPerformerMatchStats?.chartState?.values)
        viewModel.onEvent(ClubDetailsEvent.SelectTopPerformerMatchStatMetric(RecentMatchStatMetric.TACKLE_SUCCESS_RATE))
        assertEquals(listOf(0.0, 67.0), viewModel.state.selectedTopPerformerMatchStats?.chartState?.values)
        assertEquals(listOf(club to "Amy"), requestedClubs)

        viewModel.onEvent(ClubDetailsEvent.SelectTopPerformerMatchStatMetric(RecentMatchStatMetric.INTERCEPTIONS))
        assertEquals(listOf(0.0, 3.0), viewModel.state.selectedTopPerformerMatchStats?.chartState?.values)
        assertEquals(listOf(club to "Amy"), requestedClubs)

        viewModel.onEvent(ClubDetailsEvent.CloseTopPerformerMatchStats)
        assertNull(viewModel.state.selectedTopPerformerMatchStats)
        viewModel.cancelRequests()
    }

    @Test
    fun thirdBellIsRejectedWithoutChangingSubscriptionsAndMutingFreesASlot() = runTest {
        val subscriptions = FakeSubscriptions()
        val viewModel = ClubSearchViewModel(FakeRepository(), SettingsRecentClubsRepository(MapSettings()), subscriptions)
        val clubs = (1..3).map { club.copy(eaClubId = "$it") }
        clubs.forEach { viewModel.onEvent(ClubSearchEvent.ToggleFavorite(it)) }
        viewModel.onEvent(ClubSearchEvent.SetMatchNotifications(clubs[0], true))
        viewModel.onEvent(ClubSearchEvent.SetMatchNotifications(clubs[1], true))
        advanceUntilIdle()
        val enabled = viewModel.state.matchNotificationKeys
        viewModel.onEvent(ClubSearchEvent.SetMatchNotifications(clubs[2], true))
        advanceUntilIdle()
        assertEquals(enabled, viewModel.state.matchNotificationKeys)
        assertNotNull(viewModel.state.matchNotificationsError)
        assertEquals(3, viewModel.state.favoriteClubs.size)
        viewModel.onEvent(ClubSearchEvent.SetMatchNotifications(clubs[0], false))
        viewModel.onEvent(ClubSearchEvent.SetMatchNotifications(clubs[2], true))
        advanceUntilIdle()
        assertNull(viewModel.state.matchNotificationsError)
        assertEquals(setOf("ea_common-gen4_2", "ea_common-gen4_3"), viewModel.state.matchNotificationKeys)
        viewModel.cancelRequests()
    }

    @Test
    fun openingTheScreenShowsTheAccountsSubscriptionsAndWritesNothing() = runTest {
        val subscriptions = FakeSubscriptions().apply { stored = listOf(subscription("1")) }
        val viewModel = ClubSearchViewModel(FakeRepository(), SettingsRecentClubsRepository(MapSettings()), subscriptions)
        viewModel.onEvent(ClubSearchEvent.LoadHistory)
        advanceUntilIdle()
        assertTrue(viewModel.state.favoriteClubs.isEmpty())
        assertEquals(setOf("ea_common-gen4_1"), viewModel.state.matchNotificationKeys)
        assertTrue(subscriptions.changes.isEmpty())
        assertEquals(listOf(subscription("1")), subscriptions.stored)
        viewModel.cancelRequests()
    }

    @Test
    fun enablingABellKeepsASubscriptionAddedByAnotherDeviceInTheMeantime() = runTest {
        val subscriptions = FakeSubscriptions()
        val viewModel = ClubSearchViewModel(FakeRepository(), SettingsRecentClubsRepository(MapSettings()), subscriptions)
        viewModel.onEvent(ClubSearchEvent.LoadHistory)
        advanceUntilIdle()
        subscriptions.stored = listOf(subscription("1"))
        viewModel.onEvent(ClubSearchEvent.SetMatchNotifications(club, true))
        advanceUntilIdle()
        assertEquals(setOf("ea_common-gen4_1", "ea_common-gen4_900"), viewModel.state.matchNotificationKeys)
        viewModel.cancelRequests()
    }

    @Test
    fun aBellRejectedBecauseAnotherDeviceUsedBothSlotsShowsThoseSubscriptions() = runTest {
        val subscriptions = FakeSubscriptions()
        val viewModel = ClubSearchViewModel(FakeRepository(), SettingsRecentClubsRepository(MapSettings()), subscriptions)
        viewModel.onEvent(ClubSearchEvent.LoadHistory)
        advanceUntilIdle()
        subscriptions.stored = listOf(subscription("1"), subscription("2"))
        viewModel.onEvent(ClubSearchEvent.SetMatchNotifications(club, true))
        advanceUntilIdle()
        assertNotNull(viewModel.state.matchNotificationsError)
        assertEquals(setOf("ea_common-gen4_1", "ea_common-gen4_2"), viewModel.state.matchNotificationKeys)
        viewModel.cancelRequests()
    }

    @Test
    fun removingAFavoriteSwitchesOffOnlyItsOwnSubscription() = runTest {
        val subscriptions = FakeSubscriptions()
        val viewModel = ClubSearchViewModel(FakeRepository(), SettingsRecentClubsRepository(MapSettings()), subscriptions)
        viewModel.onEvent(ClubSearchEvent.ToggleFavorite(club))
        viewModel.onEvent(ClubSearchEvent.SetMatchNotifications(club, true))
        advanceUntilIdle()
        subscriptions.stored += subscription("1")
        viewModel.onEvent(ClubSearchEvent.ToggleFavorite(club))
        advanceUntilIdle()
        assertEquals(listOf(subscription("1")), subscriptions.stored)
        assertEquals(setOf("ea_common-gen4_1"), viewModel.state.matchNotificationKeys)
        viewModel.cancelRequests()
    }

    @Test
    fun aBellThatCouldNotBeSavedStaysOffAndLoadingCanBeRetried() = runTest {
        val subscriptions = FakeSubscriptions()
        val viewModel = ClubSearchViewModel(FakeRepository(), SettingsRecentClubsRepository(MapSettings()), subscriptions)
        viewModel.onEvent(ClubSearchEvent.ToggleFavorite(club))
        assertEquals(club, viewModel.state.notificationPromptClub)
        subscriptions.failure = IllegalStateException("offline")
        viewModel.onEvent(ClubSearchEvent.SetMatchNotifications(club, true))
        assertNull(viewModel.state.notificationPromptClub)
        assertTrue(viewModel.state.isSyncingMatchNotifications)
        advanceUntilIdle()
        assertTrue(viewModel.state.matchNotificationKeys.isEmpty())
        assertEquals("offline", viewModel.state.matchNotificationsError?.message)
        assertFalse(viewModel.state.isSyncingMatchNotifications)
        assertEquals(listOf(club), viewModel.state.favoriteClubs)
        subscriptions.failure = null
        viewModel.onEvent(ClubSearchEvent.RetryMatchNotifications)
        advanceUntilIdle()
        assertNull(viewModel.state.matchNotificationsError)
        assertFalse(viewModel.state.isSyncingMatchNotifications)
        viewModel.cancelRequests()
    }

    private fun subscription(clubId: String) = FavoriteMatchSubscription(clubId, "common-gen4", "Club $clubId", "other-device-$clubId")

    private fun emptyRecentPlayerMatchStatsUseCase() = LoadRecentPlayerMatchStatsUseCase(
        PlayerMatchHistoryRepository { RecentPlayerMatchStatsResult(emptyList(), emptyList()) },
    )

    private fun searchViewModel(repository: FakeRepository) =
        ClubSearchViewModel(repository, SettingsRecentClubsRepository(MapSettings()), FakeSubscriptions())

    private class FakeSubscriptions : FavoriteMatchSubscriptionsRepository {
        var stored = emptyList<FavoriteMatchSubscription>()
        var failure: Throwable? = null
        val changes = mutableListOf<Pair<ClubDefinition, Boolean>>()

        override suspend fun load(): Result<List<FavoriteMatchSubscription>> = runCatching {
            failure?.let { throw it }
            stored
        }

        override suspend fun setEnabled(
            club: ClubDefinition,
            enabled: Boolean,
        ): Result<List<FavoriteMatchSubscription>> = runCatching {
            failure?.let { throw it }
            changes += club to enabled
            stored = MatchSubscriptionPolicy.withSubscription(stored, club, enabled) { "activation-${changes.size}" }
            stored
        }
    }

    private class FakeRepository : ClubStatsRepository {
        val queries = mutableListOf<String>()
        val statsRequests = mutableListOf<Pair<ClubDefinition, ProClubMatchType>>()
        val resultsRequests = mutableListOf<Pair<ClubDefinition, ProClubMatchType>>()
        val summaryRequests = mutableListOf<ClubDefinition>()
        var search: suspend (String) -> Result<List<DomainClubDefinition>> = { Result.success(emptyList()) }
        var stats: suspend (ClubDefinition, ProClubMatchType) -> Result<ClubStats> = { club, _ -> Result.success(statsFor(club)) }
        var results: suspend (ClubDefinition, ProClubMatchType) -> Result<List<ClubMatchResult>> = { _, _ -> Result.success(emptyList()) }
        var fallbackResults: (suspend (ClubDefinition, ProClubMatchType) -> Result<CachedClubResults>)? = null
        var summary: suspend (ClubDefinition) -> Result<ClubSearchSummary> = { Result.success(ClubSearchSummary(null, null, null)) }

        override suspend fun searchClubs(query: String): Result<List<DomainClubDefinition>> {
            queries += query
            return search(query)
        }

        override suspend fun loadStats(): Result<ClubStats> = error("Browsing must not load the active club's stats")

        override suspend fun loadClubSummary(club: ClubDefinition): Result<ClubSearchSummary> {
            summaryRequests += club
            return summary(club)
        }

        override suspend fun loadRecentResults(
            matchType: ProClubMatchType,
            maxResults: Int,
        ): Result<List<ClubMatchResult>> = error("Browsing must not load the active club's results")

        override suspend fun loadStats(
            club: ClubDefinition,
            matchType: ProClubMatchType,
        ): Result<ClubStats> {
            statsRequests += club to matchType
            return stats(club, matchType)
        }

        override suspend fun loadRecentResults(
            club: ClubDefinition,
            matchType: ProClubMatchType,
            maxResults: Int,
        ): Result<List<ClubMatchResult>> {
            resultsRequests += club to matchType
            return results(club, matchType)
        }

        override suspend fun loadRecentResultsWithFallback(
            club: ClubDefinition,
            matchType: ProClubMatchType,
            maxResults: Int,
        ): Result<CachedClubResults> = fallbackResults?.invoke(club, matchType)
            ?: loadRecentResults(club, matchType, maxResults).map { CachedClubResults(it) }

        override suspend fun loadPlayerNames(): Result<List<String>> = error("Browsing must not load the active club's players")
        override suspend fun loadPlayerNames(club: ClubDefinition): Result<List<String>> = error("Unexpected separate player request")
        override suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats> = error("Browsing must not use active-club player dialogs")
    }

    companion object {
        private fun statsFor(club: ClubDefinition) = ClubStats(club.displayName, 10, 6, 1, 3)
        private fun match(id: String) = ClubMatchResult(id, "100", "Opponent", 2, 1, null)
    }
}

private fun ClubDefinition.toDomainClubDefinition() = DomainClubDefinition(
    key = key,
    eaClubId = eaClubId,
    platform = platform,
    displayName = displayName,
)
