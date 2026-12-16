package com.example.clubsrating.presentation.summary

import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import com.example.clubsrating.domain.model.auth.LoginSession
import com.example.clubsrating.domain.model.config.DomainClubDefinition
import com.example.clubsrating.domain.model.home.HomeDashboard
import com.example.clubsrating.domain.repository.LoginRepository
import com.example.clubsrating.domain.usecase.home.LoadHomeDashboardUseCase
import com.example.clubsrating.domain.usecase.login.RestoreSessionUseCase
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchDetails
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchPlayerStats
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchResult
import com.example.clubsrating.feature.clubstats.domain.model.ClubPlayerStats
import com.example.clubsrating.feature.clubstats.domain.model.ClubSearchSummary
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType
import com.example.clubsrating.feature.clubstats.domain.model.RecentPlayerMatchStatsResult
import com.example.clubsrating.feature.clubstats.domain.model.mergeRecentPlayerMatchStats
import com.example.clubsrating.feature.clubstats.domain.repository.ClubStatsRepository
import com.example.clubsrating.feature.clubstats.domain.repository.PlayerMatchHistoryRepository
import com.example.clubsrating.feature.clubstats.domain.usecase.LoadClubPlayerStatsUseCase
import com.example.clubsrating.feature.clubstats.domain.usecase.LoadRecentPlayerMatchStatsUseCase
import com.example.clubsrating.feature.clubstats.presentation.components.RecentMatchStatMetric
import com.example.clubsrating.feature.poll.domain.model.PlayerRatingEntry
import com.example.clubsrating.feature.poll.domain.model.PlayerSummary
import com.example.clubsrating.feature.poll.domain.model.PollSession
import com.example.clubsrating.feature.poll.domain.model.PotdSession
import com.example.clubsrating.feature.poll.domain.model.PotdWinner
import com.example.clubsrating.feature.poll.domain.repository.PollRepository
import com.example.clubsrating.feature.poll.domain.repository.PotdRepository
import com.example.clubsrating.feature.poll.domain.usecase.poll.LoadPlayerRatingsUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.LoadPlayerPotdTitlesCountUseCase
import com.example.clubsrating.presentation.home.HomeScreenEvent
import com.example.clubsrating.presentation.home.HomeViewModel
import com.example.clubsrating.presentation.summary.details.PlayerRatingsDetailScreenEvent
import com.example.clubsrating.presentation.summary.details.PlayerRatingsDetailViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class RecentMatchStatsViewModelTest {
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun homeFiltersWithoutReloadingAndKeepsTheSelectionOnRefresh() = runTest {
        val clubs = FakeStatsRepository()
        val viewModel = homeViewModel("Alex", FakePollRepository(), clubs, FakeLoginRepository())
        advanceUntilIdle()
        assertEquals(listOf(3.0), viewModel.state.recentMatchStats.values)
        assertFalse(viewModel.state.isLoading)
        assertEquals(1, clubs.matchRequests)
        viewModel.onEvent(HomeScreenEvent.SelectMatchStatMetric(RecentMatchStatMetric.ASSISTS))
        assertEquals(listOf(1.0), viewModel.state.recentMatchStats.values)
        viewModel.onEvent(HomeScreenEvent.SelectMatchStatMetric(RecentMatchStatMetric.PASS_SUCCESS_RATE))
        assertEquals(listOf(80.0), viewModel.state.recentMatchStats.values)
        assertEquals(1, clubs.matchRequests)
        viewModel.onEvent(HomeScreenEvent.Refresh)
        advanceUntilIdle()
        assertEquals(2, clubs.matchRequests)
        assertEquals(RecentMatchStatMetric.PASS_SUCCESS_RATE, viewModel.state.recentMatchStats.selectedMetric)
        assertEquals(listOf(80.0), viewModel.state.recentMatchStats.values)
    }

    @Test
    fun homeAndPlayerDetailsExposeTackleRatesWithoutReloadingOnFilterChanges() = runTest {
        val clubs = FakeStatsRepository()
        val home = homeViewModel("Alex", FakePollRepository(), clubs, FakeLoginRepository())
        val detail = PlayerRatingsDetailViewModel(
            "Sam",
            LoadPlayerRatingsUseCase(FakePollRepository()),
            LoadPlayerPotdTitlesCountUseCase(FakePotdRepository()),
            LoadRecentPlayerMatchStatsUseCase(clubs),
        )
        advanceUntilIdle()
        assertEquals(60, home.state.playerStats?.tackleSuccessRate)
        val initialRequests = clubs.matchRequests

        home.onEvent(HomeScreenEvent.SelectMatchStatMetric(RecentMatchStatMetric.TACKLE_SUCCESS_RATE))
        detail.onEvent(PlayerRatingsDetailScreenEvent.SelectMatchStatMetric(RecentMatchStatMetric.TACKLE_SUCCESS_RATE))
        assertEquals(listOf(60.0), home.state.recentMatchStats.values)
        assertEquals(listOf(60.0), detail.state.recentMatchStats.values)
        assertEquals(initialRequests, clubs.matchRequests)

        home.onEvent(HomeScreenEvent.Refresh)
        detail.onEvent(PlayerRatingsDetailScreenEvent.RefreshRatingsScreen)
        advanceUntilIdle()
        assertEquals(RecentMatchStatMetric.TACKLE_SUCCESS_RATE, home.state.recentMatchStats.selectedMetric)
        assertEquals(RecentMatchStatMetric.TACKLE_SUCCESS_RATE, detail.state.recentMatchStats.selectedMetric)
        assertEquals(listOf(60.0), home.state.recentMatchStats.values)
        assertEquals(listOf(60.0), detail.state.recentMatchStats.values)

        clubs.statsResult = Result.success(ClubPlayerStats("Alex", 1, 3, 1, 80))
        home.onEvent(HomeScreenEvent.Refresh)
        advanceUntilIdle()
        assertEquals(null, home.state.playerStats?.tackleSuccessRate)
    }

    @Test
    fun homeAndPlayerDetailsFilterInterceptionsAndKeepTheMetricAfterRefresh() = runTest {
        val clubs = FakeStatsRepository()
        val home = homeViewModel("Alex", FakePollRepository(), clubs, FakeLoginRepository())
        val detail = PlayerRatingsDetailViewModel(
            "Sam",
            LoadPlayerRatingsUseCase(FakePollRepository()),
            LoadPlayerPotdTitlesCountUseCase(FakePotdRepository()),
            LoadRecentPlayerMatchStatsUseCase(clubs),
        )
        advanceUntilIdle()
        val initialRequests = clubs.matchRequests
        home.onEvent(HomeScreenEvent.SelectMatchStatMetric(RecentMatchStatMetric.INTERCEPTIONS))
        detail.onEvent(PlayerRatingsDetailScreenEvent.SelectMatchStatMetric(RecentMatchStatMetric.INTERCEPTIONS))
        assertEquals(listOf(2.0), home.state.recentMatchStats.values)
        assertEquals(listOf(2.0), detail.state.recentMatchStats.values)
        assertEquals(initialRequests, clubs.matchRequests)

        home.onEvent(HomeScreenEvent.Refresh)
        detail.onEvent(PlayerRatingsDetailScreenEvent.RefreshRatingsScreen)
        advanceUntilIdle()
        assertEquals(RecentMatchStatMetric.INTERCEPTIONS, home.state.recentMatchStats.selectedMetric)
        assertEquals(RecentMatchStatMetric.INTERCEPTIONS, detail.state.recentMatchStats.selectedMetric)
        assertEquals(listOf(2.0), home.state.recentMatchStats.values)
        assertEquals(listOf(2.0), detail.state.recentMatchStats.values)
    }

    @Test
    fun homeRefreshReloadsAllSourcesAndKeepsContentWhilePreventingOverlappingLoads() = runTest {
        val clubs = FakeStatsRepository()
        val polls = FakePollRepository().apply {
            ratingsResult = Result.success(listOf(PlayerRatingEntry("Alex", 5, "voter", "poll", 1_000)))
        }
        val login = FakeLoginRepository().apply {
            sessionResult = Result.success(LoginSession("Alex", true, "club"))
        }
        val viewModel = homeViewModel("Alex", polls, clubs, login)
        assertTrue(viewModel.state.isLoading)
        assertFalse(viewModel.state.isRefreshing)
        viewModel.onEvent(HomeScreenEvent.Refresh)
        advanceUntilIdle()
        assertEquals(1, clubs.matchRequests)
        val previousState = viewModel.state

        val gate = CompletableDeferred<Unit>()
        clubs.historyGate = gate
        clubs.alexGoals = 7
        clubs.statsResult = Result.success(ClubPlayerStats("Alex", 2, 7, 4, 90))
        polls.ratingsResult = Result.success(listOf(PlayerRatingEntry("Alex", 8, "voter", "new-poll", 2_000)))
        login.sessionResult = Result.success(LoginSession("Alex", false, "club"))
        viewModel.onEvent(HomeScreenEvent.Refresh)
        viewModel.onEvent(HomeScreenEvent.Refresh)
        advanceUntilIdle()
        assertTrue(viewModel.state.isLoading)
        assertTrue(viewModel.state.isRefreshing)
        assertEquals(previousState.playerStats, viewModel.state.playerStats)
        assertEquals(previousState.chartEntries, viewModel.state.chartEntries)
        assertEquals(previousState.recentMatchStats, viewModel.state.recentMatchStats)
        assertTrue(viewModel.state.isHostUser)
        assertEquals(2, clubs.matchRequests)
        assertEquals(2, clubs.statsRequests)
        assertEquals(2, polls.requests)
        assertEquals(2, login.requests)

        viewModel.onEvent(HomeScreenEvent.SelectMatchStatMetric(RecentMatchStatMetric.ASSISTS))
        viewModel.onEvent(HomeScreenEvent.Refresh)
        gate.complete(Unit)
        advanceUntilIdle()
        assertFalse(viewModel.state.isLoading)
        assertFalse(viewModel.state.isRefreshing)
        assertFalse(viewModel.state.isHostUser)
        assertEquals(7, viewModel.state.playerStats?.goals)
        assertEquals(8.0, viewModel.state.chartEntries.single().average)
        assertEquals(7, viewModel.state.recentMatchStats.matches.single().goals)
        assertEquals(RecentMatchStatMetric.ASSISTS, viewModel.state.recentMatchStats.selectedMetric)
        assertEquals(listOf(1.0), viewModel.state.recentMatchStats.values)
        assertEquals(2, clubs.matchRequests)
    }

    @Test
    fun dashboardUseCaseGroupsRatingsAndExcludesInvalidLowOutliers() = runTest {
        val polls = FakePollRepository().apply {
            ratingsResult = Result.success(
                listOf(
                    PlayerRatingEntry("Alex", 8, "one", "poll", 1_000),
                    PlayerRatingEntry("Alex", 8, "two", "poll", 1_001),
                    PlayerRatingEntry("Alex", 1, "three", "poll", 1_002),
                ),
            )
        }
        val clubs = FakeStatsRepository()
        val result = LoadHomeDashboardUseCase(
            LoadPlayerRatingsUseCase(polls),
            LoadClubPlayerStatsUseCase(clubs),
            RestoreSessionUseCase(FakeLoginRepository()),
            LoadRecentPlayerMatchStatsUseCase(clubs),
        )("Alex")

        val group = assertNotNull(result.ratingGroups).single()
        assertEquals(8.0, group.average)
        assertEquals(listOf(true, true, false), group.ratings.map { it.isValid })
        assertEquals("Alex", result.playerName)
    }

    @Test
    fun aPlayerWithoutEaStatsIsNotAnErrorOnHome() = runTest {
        val clubs = FakeStatsRepository().apply {
            statsResult = Result.failure(IllegalStateException("Fuer Alex wurden keine Spielerstatistiken gefunden."))
        }

        assertNull(homeDashboardFor(clubs).error)
    }

    @Test
    fun eaStatsThatCouldNotBeLoadedAreAnErrorOnHome() = runTest {
        val clubs = FakeStatsRepository().apply {
            statsResult = Result.failure(AppFailureException(AppError.NO_INTERNET, "offline"))
        }

        assertEquals(AppError.NO_INTERNET, homeDashboardFor(clubs).error)
    }

    private suspend fun homeDashboardFor(clubs: FakeStatsRepository): HomeDashboard {
        val polls = FakePollRepository().apply { ratingsResult = Result.success(emptyList()) }
        val login = FakeLoginRepository().apply { sessionResult = Result.success(LoginSession("Alex", false, "club")) }
        return LoadHomeDashboardUseCase(
            LoadPlayerRatingsUseCase(polls),
            LoadClubPlayerStatsUseCase(clubs),
            RestoreSessionUseCase(login),
            LoadRecentPlayerMatchStatsUseCase(clubs),
        )("Alex")
    }

    @Test
    fun failedHomeRefreshKeepsPreviousDataAndReportsErrors() = runTest {
        val clubs = FakeStatsRepository()
        val polls = FakePollRepository().apply {
            ratingsResult = Result.success(listOf(PlayerRatingEntry("Alex", 5, "voter", "poll", 1_000)))
        }
        val login = FakeLoginRepository().apply {
            sessionResult = Result.success(LoginSession("Alex", true, "club"))
        }
        val viewModel = homeViewModel("Alex", polls, clubs, login)
        advanceUntilIdle()
        val previousState = viewModel.state
        clubs.failMatches = true
        clubs.statsResult = Result.failure(IllegalStateException("Stats unavailable"))
        polls.ratingsResult = Result.failure(IllegalStateException("Ratings unavailable"))
        login.sessionResult = Result.failure(IllegalStateException("Session unavailable"))

        viewModel.onEvent(HomeScreenEvent.Refresh)
        advanceUntilIdle()
        assertEquals(previousState.playerStats, viewModel.state.playerStats)
        assertEquals(previousState.chartEntries, viewModel.state.chartEntries)
        assertEquals(previousState.recentMatchStats.matches, viewModel.state.recentMatchStats.matches)
        assertTrue(viewModel.state.isHostUser)
        assertFalse(viewModel.state.isLoading)
        assertFalse(viewModel.state.isRefreshing)
        assertEquals(AppError.UNKNOWN, viewModel.state.error)
        assertTrue(viewModel.state.recentMatchStats.errorMessage.orEmpty().contains("EA 403"))

        clubs.failMatches = false
        clubs.emptyMatches = true
        polls.ratingsResult = Result.success(emptyList())
        clubs.statsResult = Result.success(ClubPlayerStats("Alex", 0, 0, 0, 0))
        login.sessionResult = Result.success(null)
        viewModel.onEvent(HomeScreenEvent.Refresh)
        advanceUntilIdle()
        assertTrue(viewModel.state.chartEntries.isEmpty())
        assertTrue(viewModel.state.recentMatchStats.matches.isEmpty())
        assertEquals(0, viewModel.state.playerStats?.goals)
        assertFalse(viewModel.state.isHostUser)
        assertEquals(null, viewModel.state.error)
        assertEquals(null, viewModel.state.recentMatchStats.errorMessage)
    }

    @Test
    fun detailUsesTheSelectedPlayerEvenWithoutRatingsAndKeepsFilterOnRefresh() = runTest {
        val clubs = FakeStatsRepository()
        val viewModel = PlayerRatingsDetailViewModel(
            playerName = "Sam",
            loadPlayerRatingsUseCase = LoadPlayerRatingsUseCase(FakePollRepository()),
            loadPlayerPotdTitlesCountUseCase = LoadPlayerPotdTitlesCountUseCase(FakePotdRepository()),
            loadRecentPlayerMatchStatsUseCase = LoadRecentPlayerMatchStatsUseCase(clubs),
        )
        advanceUntilIdle()
        assertTrue(viewModel.state.monthGroups.isEmpty())
        assertEquals(listOf(4.0), viewModel.state.recentMatchStats.values)
        viewModel.onEvent(PlayerRatingsDetailScreenEvent.SelectMatchStatMetric(RecentMatchStatMetric.ASSISTS))
        assertEquals(listOf(2.0), viewModel.state.recentMatchStats.values)
        assertEquals(1, clubs.matchRequests)
        viewModel.onEvent(PlayerRatingsDetailScreenEvent.RefreshRatingsScreen)
        advanceUntilIdle()
        assertEquals(2, clubs.matchRequests)
        assertEquals(RecentMatchStatMetric.ASSISTS, viewModel.state.recentMatchStats.selectedMetric)
        assertEquals(listOf(2.0), viewModel.state.recentMatchStats.values)
        assertFalse(viewModel.state.isLoading)
    }

    @Test
    fun matchErrorsRemainVisibleAfterConsumingUnrelatedScreenErrors() = runTest {
        val clubs = FakeStatsRepository().apply { failMatches = true }
        val useCase = LoadRecentPlayerMatchStatsUseCase(clubs)
        val home = homeViewModel("Alex", FakePollRepository(), clubs, FakeLoginRepository())
        val detail = PlayerRatingsDetailViewModel(
            "Sam",
            LoadPlayerRatingsUseCase(FakePollRepository()),
            LoadPlayerPotdTitlesCountUseCase(FakePotdRepository()),
            useCase,
        )
        advanceUntilIdle()
        assertTrue(home.state.recentMatchStats.errorMessage.orEmpty().contains("EA 403"))
        assertTrue(detail.state.recentMatchStats.errorMessage.orEmpty().contains("EA 403"))
        assertTrue(home.state.recentMatchStats.values.isEmpty())
        assertTrue(detail.state.recentMatchStats.values.isEmpty())
    }
}

private fun homeViewModel(
    playerName: String,
    polls: PollRepository,
    clubs: FakeStatsRepository,
    login: LoginRepository,
) = HomeViewModel(
    playerName = playerName,
    loadHomeDashboardUseCase = LoadHomeDashboardUseCase(
        loadPlayerRatingsUseCase = LoadPlayerRatingsUseCase(polls),
        loadClubPlayerStatsUseCase = LoadClubPlayerStatsUseCase(clubs),
        restoreSessionUseCase = RestoreSessionUseCase(login),
        loadRecentPlayerMatchStatsUseCase = LoadRecentPlayerMatchStatsUseCase(clubs),
    ),
)

private class FakeStatsRepository :
    ClubStatsRepository,
    PlayerMatchHistoryRepository {
    var matchRequests = 0
    var failMatches = false
    var emptyMatches = false
    var alexGoals = 3
    var historyGate: CompletableDeferred<Unit>? = null
    var statsRequests = 0
    var statsResult = Result.success(ClubPlayerStats("Alex", 1, 3, 1, 80, tackleSuccessRate = 60))

    override suspend fun loadRecentMatches(playerName: String): RecentPlayerMatchStatsResult {
        val result = loadRecentResults(ClubDefinition("test", "1", "common-gen5", "Test"), ProClubMatchType.LEAGUE)
        return RecentPlayerMatchStatsResult(
            mergeRecentPlayerMatchStats(playerName, result.getOrNull().orEmpty()),
            listOfNotNull(result.exceptionOrNull()?.message),
        )
    }

    override suspend fun loadRecentResults(
        club: ClubDefinition,
        matchType: ProClubMatchType,
        maxResults: Int,
    ): Result<List<ClubMatchResult>> {
        matchRequests++
        historyGate?.await()
        if (failMatches) return Result.failure(IllegalStateException("EA 403"))
        if (emptyMatches) return Result.success(emptyList())
        return Result.success(
            listOf(
                ClubMatchResult(
                    "match",
                    "opponent",
                    "Rival",
                    1,
                    0,
                    null,
                    ClubMatchDetails(
                        null,
                        null,
                        listOf(player("Alex", alexGoals, 1), player("Sam", 4, 2)),
                        emptyList(),
                    ),
                ),
            ),
        )
    }

    private fun player(
        name: String,
        goals: Int,
        assists: Int,
    ) = ClubMatchPlayerStats(
        name = name,
        position = null,
        secondsPlayed = null,
        rating = goals.toDouble(),
        goals = goals,
        assists = assists,
        shots = null,
        passesMade = 8,
        passAttempts = 10,
        saves = null,
        redCards = null,
        isManOfTheMatch = false,
        tacklesMade = 3,
        tackleAttempts = 5,
        interceptions = 2,
    )

    override suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats> {
        statsRequests++
        return statsResult
    }

    override suspend fun loadStats(
        club: ClubDefinition,
        matchType: ProClubMatchType,
    ): Result<ClubStats> = error("Not used")

    override suspend fun loadStats(): Result<ClubStats> = error("Not used")

    override suspend fun searchClubs(query: String): Result<List<DomainClubDefinition>> = error("Not used")

    override suspend fun loadClubSummary(club: ClubDefinition): Result<ClubSearchSummary> = error("Not used")

    override suspend fun loadRecentResults(
        matchType: ProClubMatchType,
        maxResults: Int,
    ): Result<List<ClubMatchResult>> = error("Not used")

    override suspend fun loadPlayerNames(): Result<List<String>> = error("Not used")

    override suspend fun loadPlayerNames(club: ClubDefinition): Result<List<String>> = error("Not used")
}

private class FakeLoginRepository : LoginRepository {
    var requests = 0
    var sessionResult: Result<LoginSession?> = Result.success(LoginSession("Alex", false, "club"))

    override suspend fun restoreSession(): Result<LoginSession?> {
        requests++
        return sessionResult
    }
}

private class FakePollRepository : PollRepository {
    var requests = 0
    var ratingsResult: Result<List<PlayerRatingEntry>> = Result.success(emptyList())

    override suspend fun loadPlayerRatings(playerName: String): Result<List<PlayerRatingEntry>> {
        requests++
        return ratingsResult
    }

    override suspend fun startPollAsHost(
        durationMs: Long,
        selectedParticipants: List<String>,
    ): Result<Long> = error("Not used")

    override suspend fun submitRatings(ratingsMap: Map<String, Int>): Result<Unit> = error("Not used")

    override suspend fun endPoll(): Result<Unit> = error("Not used")

    override suspend fun resetAllRatingsAsHost(): Result<Unit> = error("Not used")

    override suspend fun hasUserVoted(): Result<Boolean> = error("Not used")

    override suspend fun isCurrentUserHost(): Result<Boolean> = error("Not used")

    override suspend fun loadCurrentPollSummary(): Result<List<PlayerSummary>> = error("Not used")

    override fun observePollState(): Flow<Result<PollSession>> = error("Not used")
}

private class FakePotdRepository : PotdRepository {
    override suspend fun loadPlayerPotdTitlesCount(playerName: String): Result<Int> = Result.success(0)

    override suspend fun startPotdAsHost(
        durationMs: Long,
        selectedParticipants: List<String>,
    ): Result<Long> = error("Not used")

    override suspend fun submitVote(selectedPlayerName: String): Result<Unit> = error("Not used")

    override suspend fun endPotdAsHost(): Result<Unit> = error("Not used")

    override suspend fun hasUserVoted(): Result<Boolean> = error("Not used")

    override suspend fun isCurrentUserHost(): Result<Boolean> = error("Not used")

    override suspend fun loadCurrentWinner(): Result<PotdWinner?> = error("Not used")

    override fun observePotdState(): Flow<Result<PotdSession>> = error("Not used")
}
