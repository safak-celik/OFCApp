package com.example.ofcapp.presentation.login

import com.example.ofcapp.analytics.AnalyticsRecorder
import com.example.ofcapp.analytics.AuthAnalyticsEvent
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.auth.PlayerRosterCache
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubCatalog
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.demo.DemoTeam
import com.example.ofcapp.domain.model.auth.LoginSession
import com.example.ofcapp.domain.model.config.DomainClubDefinition
import com.example.ofcapp.domain.model.config.DynamicClubConfig
import com.example.ofcapp.domain.repository.AppConfigRepository
import com.example.ofcapp.domain.repository.LoginRepository
import com.example.ofcapp.domain.usecase.config.LoadDynamicClubConfigUseCase
import com.example.ofcapp.domain.usecase.login.LoginUseCase
import com.example.ofcapp.domain.usecase.login.LogoutUseCase
import com.example.ofcapp.domain.usecase.login.RestoreSessionUseCase
import com.example.ofcapp.feature.clubstats.domain.model.ClubMatchResult
import com.example.ofcapp.feature.clubstats.domain.model.ClubPlayerStats
import com.example.ofcapp.feature.clubstats.domain.model.ClubSearchSummary
import com.example.ofcapp.feature.clubstats.domain.model.ClubStats
import com.example.ofcapp.feature.clubstats.domain.model.ProClubMatchType
import com.example.ofcapp.feature.clubstats.domain.repository.ClubStatsRepository
import com.russhwolf.settings.MapSettings
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    private val clubA = ClubDefinition("login_test_a", "101", "common-gen5", "Club A")
    private val clubB = ClubDefinition("login_test_b", "202", "common-gen4", "Club B")

    @Test
    fun demoTeamRemainsSelectableWhenStartupServicesDoNotRespond() = runTest {
        val originalClub = ActiveClub.current
        val originalClubs = ClubCatalog.registeredClubs
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        DemoTeam.enabled = true
        try {
            val names = FakeNamesRepository()
            val login = object : LoginRepository {
                override suspend fun restoreSession(): Result<LoginSession?> = CompletableDeferred<Result<LoginSession?>>().await()
                override suspend fun login(
                    playerName: String,
                    password: String,
                ): Result<LoginSession> = error("Not used")
                override suspend fun logout(): Result<Unit> = error("Not used")
            }
            val config = object : AppConfigRepository {
                override suspend fun checkAppStatus(): Result<Boolean> = Result.success(true)
                override suspend fun loadDynamicClubConfig(forceRefresh: Boolean): Result<DynamicClubConfig> =
                    CompletableDeferred<Result<DynamicClubConfig>>().await()
            }
            val model = LoginViewModel(
                RestoreSessionUseCase(login),
                LoginUseCase(login),
                LogoutUseCase(login),
                names,
                LoadDynamicClubConfigUseCase(config),
                PlayerRosterCache(MapSettings()),
            )
            advanceUntilIdle()
            assertTrue(model.state.isSessionResolved)
            assertTrue(DemoTeam.club in model.state.clubs)
            model.onEvent(LoginEvent.SelectClub(DemoTeam.club.key))
            advanceUntilIdle()
            assertEquals(DemoTeam.players, model.state.players)
            assertFalse(model.state.isPlayersLoading)
            assertTrue(names.requests.isEmpty())
        } finally {
            DemoTeam.enabled = false
            ClubCatalog.applyRemoteClubs(originalClubs)
            ActiveClub.setCurrent(originalClub)
            Dispatchers.resetMain()
        }
    }

    @Test
    fun selectedPlayerDoesNotHideOtherDropdownOptions() {
        val state = LoginViewState.empty().copy(
            players = listOf("Sam", "Alex"),
            selectedPlayer = "Alex",
            playerSearchQuery = "Alex",
        )
        assertEquals(listOf("Alex", "Sam"), state.filteredPlayers)
        assertEquals(listOf("Alex"), state.copy(selectedPlayer = "").filteredPlayers)
    }

    @Test
    fun loginDropdownContainsOnlyRegisteredClubsAfterEaSearchResultsAreAdded() = runTest {
        val originalClub = ActiveClub.current
        val originalClubs = ClubCatalog.all
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val model = createViewModel(FakeNamesRepository(), PlayerRosterCache(MapSettings()))
            advanceUntilIdle()

            val unregisteredClub = ClubDefinition("ea_search_result", "303", "common-gen5", "Unregistered Club")
            ClubCatalog.registerEaSearchResults(listOf(unregisteredClub))
            model.onEvent(LoginEvent.RefreshRegisteredClubs)

            assertEquals(listOf(clubA, clubB), model.state.clubs)
            assertFalse(unregisteredClub in model.state.clubs)
        } finally {
            ClubCatalog.applyRemoteClubs(originalClubs)
            ActiveClub.setCurrent(originalClub)
            Dispatchers.resetMain()
        }
    }

    @Test
    fun selectingAnotherClubNeverDisplaysThePreviousClubsPlayers() = runTest {
        val originalClub = ActiveClub.current
        val originalClubs = ClubCatalog.all
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val names = FakeNamesRepository()
            val model = createViewModel(names, PlayerRosterCache(MapSettings()))
            advanceUntilIdle()

            model.onEvent(LoginEvent.SelectClub(clubA.key))
            runCurrent()
            model.onEvent(LoginEvent.SelectClub(clubB.key))
            runCurrent()
            assertEquals(listOf(clubA, clubB), names.requests)

            names.pending.getValue(clubA.key).complete(Result.success(listOf("Wrong Club Player")))
            runCurrent()
            assertEquals(clubB.key, model.state.selectedClubKey)
            assertTrue(model.state.isPlayersLoading)
            assertFalse("Wrong Club Player" in model.state.players)

            names.pending.getValue(clubB.key).complete(Result.success(listOf("Correct Player")))
            advanceUntilIdle()
            assertEquals(listOf("Correct Player"), model.state.players)
            assertFalse(model.state.isPlayersLoading)
        } finally {
            ClubCatalog.applyRemoteClubs(originalClubs)
            ActiveClub.setCurrent(originalClub)
            PlayerDirectory.applyHostOverrides(emptyMap())
            PlayerDirectory.applyPasswordOverrides(emptyMap())
            Dispatchers.resetMain()
        }
    }

    @Test
    fun failedRequestKeepsCachedNamesAndRetryUpdatesTheRoster() = runTest {
        val originalClub = ActiveClub.current
        val originalClubs = ClubCatalog.all
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val settings = MapSettings()
            val cache = PlayerRosterCache(settings)
            cache.save(clubA, listOf("Cached Player")).getOrThrow()
            val names = FakeNamesRepository()
            val model = createViewModel(names, cache)
            advanceUntilIdle()

            model.onEvent(LoginEvent.SelectClub(clubA.key))
            runCurrent()
            assertEquals(listOf("Cached Player"), model.state.players)
            model.onEvent(LoginEvent.SelectPlayer("Cached Player"))
            model.onEvent(LoginEvent.UpdatePassword("123456"))
            assertTrue(model.state.canSubmit)
            names.pending.getValue(clubA.key).complete(Result.failure(IllegalStateException("EA HTTP 403")))
            advanceUntilIdle()
            assertEquals(listOf("Cached Player"), model.state.players)
            assertEquals("EA HTTP 403", model.state.playerNamesError)
            assertFalse(model.state.isPlayersLoading)
            model.onEvent(LoginEvent.UpdatePlayerSearchQuery("Cache"))
            assertEquals("", model.state.selectedPlayer)
            assertEquals("", model.state.passwordInput)
            assertFalse(model.state.canSubmit)

            names.pending[clubA.key] = CompletableDeferred()
            model.onEvent(LoginEvent.RetryPlayerNames)
            runCurrent()
            names.pending.getValue(clubA.key).complete(Result.success(listOf("New Player")))
            advanceUntilIdle()
            assertEquals(listOf("New Player"), model.state.players)
            assertEquals(listOf("New Player"), PlayerRosterCache(settings).load(clubA).getOrThrow())
            assertEquals(null, model.state.playerNamesError)
            assertFalse(model.state.canSubmit)

            names.pending[clubA.key] = CompletableDeferred()
            model.onEvent(LoginEvent.RetryPlayerNames)
            runCurrent()
            names.pending.getValue(clubA.key).complete(Result.success(emptyList()))
            advanceUntilIdle()
            assertEquals(listOf("New Player"), model.state.players)
            assertEquals(listOf("New Player"), PlayerRosterCache(settings).load(clubA).getOrThrow())
            assertTrue(model.state.playerNamesError.orEmpty().contains("keine Spielernamen"))
        } finally {
            ClubCatalog.applyRemoteClubs(originalClubs)
            ActiveClub.setCurrent(originalClub)
            PlayerDirectory.applyHostOverrides(emptyMap())
            PlayerDirectory.applyPasswordOverrides(emptyMap())
            Dispatchers.resetMain()
        }
    }

    @Test
    fun failedLoginIsTrackedWithoutSensitiveParameters() = runTest {
        val originalClub = ActiveClub.current
        val originalClubs = ClubCatalog.all
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val recorder = AnalyticsRecorder()
        try {
            val names = FakeNamesRepository()
            val pendingNames = CompletableDeferred<Result<List<String>>>()
            names.pending[clubA.key] = pendingNames
            val login = object : LoginRepository {
                override suspend fun restoreSession(): Result<LoginSession?> = Result.success(null)

                override suspend fun login(
                    playerName: String,
                    password: String,
                ): Result<LoginSession> = Result.failure(IllegalStateException("private login error"))

                override suspend fun logout(): Result<Unit> = Result.success(Unit)
            }
            val model = createViewModel(names, PlayerRosterCache(MapSettings()), login)
            advanceUntilIdle()

            model.onEvent(LoginEvent.SelectClub(clubA.key))
            runCurrent()
            pendingNames.complete(Result.success(listOf("Alex")))
            advanceUntilIdle()
            model.onEvent(LoginEvent.SelectPlayer("Alex"))
            model.onEvent(LoginEvent.UpdatePassword("123456"))
            model.onEvent(LoginEvent.SubmitLogin)
            advanceUntilIdle()

            assertEquals(
                listOf(AuthAnalyticsEvent.LOGIN_SUBMIT_CLICKED.value, AuthAnalyticsEvent.LOGIN_FAILED.value),
                recorder.events.map { it.first },
            )
            assertTrue(recorder.events.all { it.second == null })
        } finally {
            recorder.restore()
            ClubCatalog.applyRemoteClubs(originalClubs)
            ActiveClub.setCurrent(originalClub)
            PlayerDirectory.applyHostOverrides(emptyMap())
            PlayerDirectory.applyPasswordOverrides(emptyMap())
            Dispatchers.resetMain()
        }
    }

    private fun createViewModel(
        names: ClubStatsRepository,
        cache: PlayerRosterCache,
        loginRepository: LoginRepository? = null,
    ): LoginViewModel {
        val login = loginRepository ?: object : LoginRepository {
            override suspend fun restoreSession(): Result<LoginSession?> = Result.success(null)
            override suspend fun login(
                playerName: String,
                password: String,
            ): Result<LoginSession> = error("Not used")
            override suspend fun logout(): Result<Unit> = Result.success(Unit)
        }
        val config = object : AppConfigRepository {
            override suspend fun checkAppStatus(): Result<Boolean> = Result.success(true)
            override suspend fun loadDynamicClubConfig(forceRefresh: Boolean): Result<DynamicClubConfig> = Result.success(
                DynamicClubConfig(
                    clubs = listOf(clubA, clubB).map { DomainClubDefinition(it.key, it.eaClubId, it.platform, it.displayName) },
                    hostPlayersByClub = emptyMap(),
                    passwordOverridesByClub = emptyMap(),
                    blockedClubKeys = emptySet(),
                ),
            )
        }
        return LoginViewModel(
            restoreSessionUseCase = RestoreSessionUseCase(login),
            loginUseCase = LoginUseCase(login),
            logoutUseCase = LogoutUseCase(login),
            clubStatsRepository = names,
            loadDynamicClubConfigUseCase = LoadDynamicClubConfigUseCase(config),
            playerRosterCache = cache,
        )
    }

    private class FakeNamesRepository : ClubStatsRepository {
        val requests = mutableListOf<ClubDefinition>()
        val pending = mutableMapOf<String, CompletableDeferred<Result<List<String>>>>()

        override suspend fun loadPlayerNames(club: ClubDefinition): Result<List<String>> {
            requests += club
            return pending.getOrPut(club.key) { CompletableDeferred() }.await()
        }

        override suspend fun loadPlayerNames(): Result<List<String>> = error("Club must be explicit")
        override suspend fun searchClubs(query: String): Result<List<DomainClubDefinition>> = error("Not used")
        override suspend fun loadStats(): Result<ClubStats> = error("Not used")
        override suspend fun loadClubSummary(club: ClubDefinition): Result<ClubSearchSummary> = error("Not used")
        override suspend fun loadRecentResults(
            matchType: ProClubMatchType,
            maxResults: Int,
        ): Result<List<ClubMatchResult>> = error("Not used")
        override suspend fun loadStats(
            club: ClubDefinition,
            matchType: ProClubMatchType,
        ): Result<ClubStats> = error("Not used")
        override suspend fun loadRecentResults(
            club: ClubDefinition,
            matchType: ProClubMatchType,
            maxResults: Int,
        ): Result<List<ClubMatchResult>> = error("Not used")
        override suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats> = error("Not used")
    }
}
