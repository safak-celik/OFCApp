package com.example.clubsrating.application

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModelStore
import com.example.clubsrating.analytics.AnalyticsRecorder
import com.example.clubsrating.analytics.TeamAnalyticsEvent
import com.example.clubsrating.auth.LoginSession
import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.auth.PersonalTeamSwitcher
import com.example.clubsrating.auth.TeamChoice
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
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TeamSessionViewModelTest {
    private val store = ViewModelStore()
    private val session = LoginSession(playerName = "Alex", isHost = true, clubKey = "pt_common-gen5_111", isPersonal = true)
    private val switcher = FakeTeamSwitcher()
    private var exits = 0

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        store.clear()
        LoginSessionStore.clear()
        Snapshot.sendApplyNotifications()
        Dispatchers.resetMain()
    }

    @Test
    fun enteringATeamOpensTheMainApp() {
        val vm = viewModel()
        vm.onEvent(TeamSessionEvent.Enter(session))
        assertTrue(vm.state.isLoggedIn)
        assertTrue(vm.state.isPersonal)
        assertEquals("Alex", vm.state.selectedPlayer)
        assertEquals(session.clubKey, vm.state.selectedClubKey)
    }

    @Test
    fun teamPickerLoadsTheAccountsTeams() = runTest {
        val vm = viewModel()
        vm.onEvent(TeamSessionEvent.Enter(session))
        vm.onEvent(TeamSessionEvent.LoadTeams)
        assertTrue(vm.state.switcher.isLoading)
        advanceUntilIdle()

        assertEquals(switcher.choices, vm.state.switcher.teams)
        assertFalse(vm.state.switcher.isLoading)
    }

    @Test
    fun teamPickerIsOnlyAvailableForPersonalTeams() = runTest {
        val vm = viewModel()
        vm.onEvent(TeamSessionEvent.Enter(session.copy(isPersonal = false)))
        vm.onEvent(TeamSessionEvent.LoadTeams)
        advanceUntilIdle()
        assertEquals(0, switcher.loads)
    }

    @Test
    fun switchingClosesTheCurrentTeamAndIsTracked() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            val vm = viewModel()
            vm.onEvent(TeamSessionEvent.Enter(session))
            vm.onEvent(TeamSessionEvent.SwitchTeam("pt_common-gen5_222"))
            advanceUntilIdle()

            assertEquals(listOf("pt_common-gen5_222"), switcher.switchedTo)
            assertFalse(vm.state.isLoggedIn)
            assertEquals(
                listOf<Pair<String, Map<String, Any>?>>(TeamAnalyticsEvent.TEAM_SELECTED.value to mapOf("source" to "navigation")),
                recorder.events,
            )
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun failedSwitchKeepsTheCurrentTeam() = runTest {
        switcher.switchResult = Result.failure(IllegalStateException("offline"))
        val vm = viewModel()
        vm.onEvent(TeamSessionEvent.Enter(session))
        vm.onEvent(TeamSessionEvent.SwitchTeam("pt_common-gen5_222"))
        advanceUntilIdle()

        assertTrue(vm.state.isLoggedIn)
        assertTrue(vm.state.switcher.hasError)
        assertFalse(vm.state.switcher.isSwitching)
    }

    @Test
    fun switchingToTheCurrentTeamDoesNothing() = runTest {
        val vm = viewModel()
        vm.onEvent(TeamSessionEvent.Enter(session))
        vm.onEvent(TeamSessionEvent.SwitchTeam(session.clubKey))
        advanceUntilIdle()
        assertTrue(switcher.switchedTo.isEmpty())
    }

    @Test
    fun logoutOfAPersonalTeamLeavesThroughTheAccount() = runTest {
        LoginSessionStore.currentSession = session
        val vm = viewModel()
        vm.onEvent(TeamSessionEvent.Enter(session))
        vm.onEvent(TeamSessionEvent.Logout)
        advanceUntilIdle()

        assertEquals(1, exits)
        assertFalse(vm.state.isLoggedIn)
    }

    private fun viewModel(): TeamSessionViewModel =
        TeamSessionViewModel(personalTeamExit = { exits++ }, teamSwitcher = switcher).also { store.put("session", it) }

    private class FakeTeamSwitcher : PersonalTeamSwitcher {
        val choices =
            listOf(
                TeamChoice("pt_common-gen5_111", "Pro Clubs United", isActive = true),
                TeamChoice("pt_common-gen5_222", "Riverside FC", isActive = false),
            )
        var switchResult: Result<Unit> = Result.success(Unit)
        val switchedTo = mutableListOf<String>()
        var loads = 0

        override suspend fun teams(): Result<List<TeamChoice>> {
            loads++
            return Result.success(choices)
        }

        override suspend fun switchTo(teamId: String): Result<Unit> {
            switchedTo += teamId
            return switchResult
        }
    }
}
