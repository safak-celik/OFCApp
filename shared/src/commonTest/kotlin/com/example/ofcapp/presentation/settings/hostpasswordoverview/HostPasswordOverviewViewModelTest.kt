package com.example.ofcapp.presentation.settings.hostpasswordoverview

import androidx.lifecycle.ViewModelStore
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubCatalog
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.domain.model.config.DomainClubDefinition
import com.example.ofcapp.feature.clubstats.domain.model.ClubMatchResult
import com.example.ofcapp.feature.clubstats.domain.model.ClubPlayerStats
import com.example.ofcapp.feature.clubstats.domain.model.ClubSearchSummary
import com.example.ofcapp.feature.clubstats.domain.model.ClubStats
import com.example.ofcapp.feature.clubstats.domain.model.ProClubMatchType
import com.example.ofcapp.feature.clubstats.domain.repository.ClubStatsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class HostPasswordOverviewViewModelTest {
    private val originalClub = ActiveClub.current
    private val originalClubs = ClubCatalog.all
    private val originalHosts = originalClubs.associate { it.key to PlayerDirectory.hostContactsForClub(it.key) }
    private val club = ClubDefinition("password_overview_test", "123", "common-gen5", "First Club")
    private val otherClub = ClubDefinition("password_overview_other", "456", "common-gen5", "Other Club")
    private val viewModels = ViewModelStore()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        ClubCatalog.applyRemoteClubs(originalClubs + club + otherClub)
        ActiveClub.setCurrent(club)
        PlayerDirectory.applyHostOverrides(originalHosts + (club.key to listOf("Alex")) + (otherClub.key to listOf("Alex")))
        PlayerDirectory.syncPlayersFromServer(club.key, listOf("Alex", "Teammate"))
        PlayerDirectory.syncPlayersFromServer(otherClub.key, listOf("Alex", "Other Player"))
    }

    @AfterTest
    fun tearDown() {
        viewModels.clear()
        PlayerDirectory.applyHostOverrides(originalHosts)
        ClubCatalog.applyRemoteClubs(originalClubs)
        ActiveClub.setCurrent(originalClub)
        Dispatchers.resetMain()
    }

    @Test
    fun onlySelectedClubIsListedAndRefreshedEvenWhenHostOfAnotherClub() = runTest {
        val repository = FakeClubStatsRepository()
        val viewModel = HostPasswordOverviewViewModel(club.key, repository).also { viewModels.put("overview", it) }
        advanceUntilIdle()

        assertEquals(listOf("Alex", "Teammate"), viewModel.state.playerPasswords.map { it.playerName })
        assertEquals(2, viewModel.state.playerCount)

        ActiveClub.setCurrent(otherClub)
        viewModel.onEvent(HostPasswordOverviewEvent.RefreshData)
        advanceUntilIdle()

        assertEquals(listOf(club), repository.requestedClubs)
        assertEquals(listOf("Alex", "Teammate"), viewModel.state.playerPasswords.map { it.playerName })
        assertEquals(otherClub, ActiveClub.current)
        assertNull(viewModel.state.refreshError)

        repository.result = Result.failure(IllegalStateException("EA unavailable"))
        viewModel.onEvent(HostPasswordOverviewEvent.RefreshData)
        advanceUntilIdle()
        assertEquals("EA unavailable", viewModel.state.refreshError)
        assertEquals(false, viewModel.state.isRefreshing)
    }

    private class FakeClubStatsRepository : ClubStatsRepository {
        val requestedClubs = mutableListOf<ClubDefinition>()
        var result: Result<List<String>> = Result.success(listOf("Alex", "Teammate"))

        override suspend fun loadStats(
            club: ClubDefinition,
            matchType: ProClubMatchType,
        ): Result<ClubStats> = error("Unexpected stats request")
        override suspend fun loadStats(): Result<ClubStats> = error("Unexpected stats request")
        override suspend fun searchClubs(query: String): Result<List<DomainClubDefinition>> = error("Unexpected search")
        override suspend fun loadClubSummary(club: ClubDefinition): Result<ClubSearchSummary> = error("Unexpected summary")
        override suspend fun loadRecentResults(
            matchType: ProClubMatchType,
            maxResults: Int,
        ): Result<List<ClubMatchResult>> = error("Unexpected results")
        override suspend fun loadRecentResults(
            club: ClubDefinition,
            matchType: ProClubMatchType,
            maxResults: Int,
        ): Result<List<ClubMatchResult>> = error("Unexpected results")
        override suspend fun loadPlayerNames(): Result<List<String>> = error("Unscoped player request")
        override suspend fun loadPlayerNames(club: ClubDefinition): Result<List<String>> {
            requestedClubs += club
            return result
        }
        override suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats> = error("Unexpected player stats")
    }
}
