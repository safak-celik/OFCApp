package com.example.ofcapp.presentation.summary

import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.data.repository.clubstats.ClubSearchSummary
import com.example.ofcapp.data.repository.clubstats.ClubStatsRepository
import com.example.ofcapp.domain.model.auth.LoginSession
import com.example.ofcapp.domain.model.clubstats.ClubMatchDetails
import com.example.ofcapp.domain.model.clubstats.ClubMatchPlayerStats
import com.example.ofcapp.domain.model.clubstats.ClubMatchResult
import com.example.ofcapp.domain.model.clubstats.ClubPlayerStats
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import com.example.ofcapp.domain.model.clubstats.RecentPlayerMatchStatsResult
import com.example.ofcapp.domain.model.clubstats.mergeRecentPlayerMatchStats
import com.example.ofcapp.domain.model.poll.PlayerRatingEntry
import com.example.ofcapp.domain.model.poll.PlayerSummary
import com.example.ofcapp.domain.model.poll.PollSession
import com.example.ofcapp.domain.model.potd.PotdSession
import com.example.ofcapp.domain.model.potd.PotdWinner
import com.example.ofcapp.domain.repository.LoginRepository
import com.example.ofcapp.domain.repository.PlayerMatchHistoryRepository
import com.example.ofcapp.domain.repository.PollRepository
import com.example.ofcapp.domain.repository.PotdRepository
import com.example.ofcapp.domain.usecase.clubstats.LoadRecentPlayerMatchStatsUseCase
import com.example.ofcapp.domain.usecase.login.RestoreSessionUseCase
import com.example.ofcapp.domain.usecase.poll.LoadPlayerRatingsUseCase
import com.example.ofcapp.domain.usecase.potd.LoadPlayerPotdTitlesCountUseCase
import com.example.ofcapp.presentation.home.HomeScreenEvent
import com.example.ofcapp.presentation.home.HomeViewModel
import com.example.ofcapp.presentation.summary.components.RecentMatchStatMetric
import com.example.ofcapp.presentation.summary.details.PlayerRatingsDetailScreenEvent
import com.example.ofcapp.presentation.summary.details.PlayerRatingsDetailViewModel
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
        val viewModel = HomeViewModel(
            playerName = "Alex",
            loadPlayerRatingsUseCase = LoadPlayerRatingsUseCase(FakePollRepository()),
            clubStatsRepository = clubs,
            restoreSessionUseCase = RestoreSessionUseCase(FakeLoginRepository()),
            loadRecentPlayerMatchStatsUseCase = LoadRecentPlayerMatchStatsUseCase(clubs),
        )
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
        val home = HomeViewModel(
            "Alex",
            LoadPlayerRatingsUseCase(FakePollRepository()),
            clubs,
            RestoreSessionUseCase(FakeLoginRepository()),
            useCase,
        )
        val detail = PlayerRatingsDetailViewModel(
            "Sam",
            LoadPlayerRatingsUseCase(FakePollRepository()),
            LoadPlayerPotdTitlesCountUseCase(FakePotdRepository()),
            useCase,
        )
        advanceUntilIdle()
        home.onEvent(HomeScreenEvent.ConsumeErrorMessage)
        detail.onEvent(PlayerRatingsDetailScreenEvent.ConsumeErrorMessage)
        assertTrue(home.state.recentMatchStats.errorMessage.orEmpty().contains("EA 403"))
        assertTrue(detail.state.recentMatchStats.errorMessage.orEmpty().contains("EA 403"))
        assertTrue(home.state.recentMatchStats.values.isEmpty())
        assertTrue(detail.state.recentMatchStats.values.isEmpty())
    }
}

private class FakeStatsRepository :
    ClubStatsRepository,
    PlayerMatchHistoryRepository {
    var matchRequests = 0
    var failMatches = false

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
    ): Result<List<ClubMatchResult>> {
        matchRequests++
        if (failMatches) return Result.failure(IllegalStateException("EA 403"))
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
                        listOf(player("Alex", 3, 1), player("Sam", 4, 2)),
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
    ) = ClubMatchPlayerStats(name, null, null, null, goals, assists, null, 8, 10, null, null, false)

    override suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats> = Result.success(ClubPlayerStats(playerName, 1, 3, 1, 80))

    override suspend fun loadStats(
        club: ClubDefinition,
        matchType: ProClubMatchType,
    ): Result<ClubStats> = error("Not used")

    override suspend fun searchClubs(query: String): Result<List<ClubDefinition>> = error("Not used")

    override suspend fun loadClubSummary(club: ClubDefinition): Result<ClubSearchSummary> = error("Not used")

    override suspend fun loadPlayerNames(): Result<List<String>> = error("Not used")

    override suspend fun loadPlayerNames(club: ClubDefinition): Result<List<String>> = error("Not used")
}

private class FakeLoginRepository : LoginRepository {
    override suspend fun restoreSession(): Result<LoginSession?> = Result.success(LoginSession("Alex", false, "club"))

    override suspend fun login(
        playerName: String,
        password: String,
    ): Result<LoginSession> = error("Not used")

    override suspend fun logout(): Result<Unit> = error("Not used")
}

private class FakePollRepository : PollRepository {
    override suspend fun loadPlayerRatings(playerName: String): Result<List<PlayerRatingEntry>> = Result.success(emptyList())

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
