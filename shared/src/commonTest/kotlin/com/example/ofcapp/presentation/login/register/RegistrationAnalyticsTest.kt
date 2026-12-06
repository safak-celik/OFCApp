package com.example.ofcapp.presentation.login.register

import androidx.lifecycle.ViewModelStore
import com.example.ofcapp.analytics.AnalyticsRecorder
import com.example.ofcapp.analytics.AuthAnalyticsEvent
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.auth.PlayerRosterCache
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubCatalog
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.data.repository.registerteam.TeamRegistrationRepository
import com.example.ofcapp.data.repository.registerteam.TeamRegistrationSuccessHandlerAdapter
import com.example.ofcapp.domain.usecase.registerteam.RegisterTeamUseCase
import com.example.ofcapp.feature.clubstats.data.repository.ClubStatsRepositoryAdapter
import com.example.ofcapp.feature.clubstats.data.repository.EaClubStatsRepository
import com.example.ofcapp.feature.clubstats.domain.usecase.LoadClubPlayerNamesUseCase
import com.example.ofcapp.feature.clubstats.domain.usecase.SearchClubsUseCase
import com.russhwolf.settings.MapSettings
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class RegistrationAnalyticsTest {
    @Test
    fun registrationSuccessRequiresConfirmedServerResponseNotRestoredCompletion() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        val recorder = AnalyticsRecorder()
        val store = ViewModelStore()
        val originalClub = ActiveClub.current
        val club = ClubDefinition("analytics_test", "900", "common-gen5", "Example FC")
        val originalHosts = (ClubCatalog.all + club).associate { it.key to PlayerDirectory.hostContactsForClub(it.key) }
        var accepted = false
        val client = HttpClient(
            MockEngine(
                MockEngineConfig().apply {
                    dispatcher = StandardTestDispatcher(testScheduler)
                    addHandler {
                        if (accepted) {
                            respond("""{"success":true,"emailSent":true}""")
                        } else {
                            respond("private server error", HttpStatusCode.InternalServerError)
                        }
                    }
                },
            ),
        )
        try {
            val initialState = RegisterTeamScreenViewState.empty().copy(
                clubs = listOf(club),
                selectedClubKey = club.key,
                players = listOf("Alex", "Sam"),
                selectedHostPlayers = setOf("Alex"),
                email = "test@example.invalid",
            )
            val repository = TeamRegistrationRepository(client)
            val cache = PlayerRosterCache(MapSettings())
            val clubStats = ClubStatsRepositoryAdapter(EaClubStatsRepository(client))
            val searchClubs = SearchClubsUseCase(clubStats)
            val loadPlayerNames = LoadClubPlayerNamesUseCase(clubStats)
            val registerTeam = RegisterTeamUseCase(repository, TeamRegistrationSuccessHandlerAdapter())
            val viewModel = RegisterTeamScreenViewModel(searchClubs, loadPlayerNames, registerTeam, cache, initialState)
                .also { store.put("registration", it) }
            viewModel.onEvent(RegisterTeamScreenEvent.SubmitRegistration)
            advanceUntilIdle()
            assertFalse(viewModel.state.isRegistrationComplete)
            assertEquals(originalClub, ActiveClub.current)
            assertEquals(originalHosts.getValue(club.key), PlayerDirectory.hostContactsForClub(club.key))
            assertEquals(listOf(AuthAnalyticsEvent.REGISTER_FAILED.value), recorder.events.map { it.first })
            accepted = true
            viewModel.onEvent(RegisterTeamScreenEvent.SubmitRegistration)
            advanceUntilIdle()
            assertTrue(viewModel.state.isRegistrationComplete, viewModel.state.registrationError)
            assertEquals(club, ActiveClub.current)
            assertEquals(listOf("Alex"), PlayerDirectory.hostContactsForClub(club.key))
            assertEquals(
                listOf(AuthAnalyticsEvent.REGISTER_FAILED.value, AuthAnalyticsEvent.REGISTER_SUCCEEDED.value),
                recorder.events.map { it.first },
            )
            assertNull(recorder.events.last().second)
            RegisterTeamScreenViewModel(searchClubs, loadPlayerNames, registerTeam, cache, viewModel.state)
                .also { store.put("restored", it) }
            advanceUntilIdle()
            assertEquals(2, recorder.events.size)
        } finally {
            store.clear()
            client.close()
            PlayerDirectory.applyHostOverrides(originalHosts)
            ActiveClub.setCurrent(originalClub)
            recorder.restore()
            Dispatchers.resetMain()
        }
    }
}
