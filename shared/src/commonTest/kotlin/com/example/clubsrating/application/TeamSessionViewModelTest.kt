package com.example.clubsrating.application

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModelStore
import com.example.clubsrating.analytics.AnalyticsRecorder
import com.example.clubsrating.analytics.TeamAnalyticsEvent
import com.example.clubsrating.auth.LoginSession
import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.auth.PersonalTeamSwitcher
import com.example.clubsrating.auth.TeamChoice
import com.example.clubsrating.notifications.TeamCalendarNotificationTarget
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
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
class TeamSessionViewModelTest {
    private val store = ViewModelStore()
    private val session = LoginSession(playerName = "Alex", isHost = true, clubKey = "pt_common-gen5_111", isPersonal = true)
    private val switcher = FakeTeamSwitcher()
    private var exits = 0
    private var squadRefreshes = 0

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
    fun theTeamsAreLoadedWhenATeamIsEnteredAndThePickerNeedsTwoOfThem() = runTest {
        val vm = viewModel()
        vm.onEvent(TeamSessionEvent.Enter(session))
        assertFalse(vm.state.switcher.hasChoice)
        advanceUntilIdle()
        assertTrue(vm.state.switcher.hasChoice)

        switcher.choices = switcher.choices.take(1)
        vm.onEvent(TeamSessionEvent.LoadTeams)
        advanceUntilIdle()
        assertFalse(vm.state.switcher.hasChoice)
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
        assertNotNull(vm.state.switcher.switchFailure)

        vm.onEvent(TeamSessionEvent.DismissSwitchError)
        assertNull(vm.state.switcher.switchFailure)
        assertTrue(vm.state.switcher.hasError)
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
    fun notificationForOriginalTeamWaitsForSwitchAndCanSwitchBack() = runTest {
        val gate = CompletableDeferred<Unit>()
        switcher.switchGate = gate
        val vm = viewModel()
        val teamB = "pt_common-gen5_222"
        val targetA = TeamCalendarNotificationTarget(session.clubKey, "event", "new-request")
        vm.onEvent(TeamSessionEvent.Enter(session))
        vm.onEvent(TeamSessionEvent.SwitchTeam(teamB))
        runCurrent()

        assertTrue(vm.state.switcher.isSwitching)
        assertFalse(canOpenCalendarNotification(targetA, vm.state, targetA.requestId))
        gate.complete(Unit)
        advanceUntilIdle()
        assertFalse(vm.state.isLoggedIn)

        vm.onEvent(TeamSessionEvent.Enter(session.copy(clubKey = teamB)))
        assertEquals(CalendarTeamSwitchAction.SWITCH, calendarTeamSwitchAction(targetA, vm.state, "old-request"))
        vm.onEvent(TeamSessionEvent.SwitchTeam(targetA.teamId))
        advanceUntilIdle()
        vm.onEvent(TeamSessionEvent.Enter(session))
        assertEquals(listOf(teamB, session.clubKey), switcher.switchedTo)
        assertTrue(canOpenCalendarNotification(targetA, vm.state, targetA.requestId))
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

    @Test
    fun leavingOrDeletingTheOpenTeamClosesTheSession() = runTest {
        val vm = enteredViewModel()
        vm.onEvent(TeamSessionEvent.ActiveTeamChanged(teamId = null, isHost = false))
        advanceUntilIdle()

        assertEquals(1, exits)
        assertFalse(vm.state.isLoggedIn)
    }

    @Test
    fun aMissingTeamAfterTheSessionWasClearedDoesNotExitAgain() = runTest {
        val vm = enteredViewModel()
        LoginSessionStore.clear()
        vm.onEvent(TeamSessionEvent.ActiveTeamChanged(teamId = null, isHost = false))
        advanceUntilIdle()

        assertEquals(0, exits)
    }

    @Test
    fun losingTheOwnHostRoleUpdatesTheSessionAndReloadsTheSquad() = runTest {
        val vm = enteredViewModel()
        vm.onEvent(TeamSessionEvent.ActiveTeamChanged(session.clubKey, isHost = false))
        advanceUntilIdle()

        assertFalse(vm.state.isHost)
        assertFalse(LoginSessionStore.isCurrentUserHost)
        assertTrue(vm.state.isLoggedIn)
        assertEquals(1, squadRefreshes)
    }

    @Test
    fun anUnchangedMembershipDoesNothing() = runTest {
        val vm = enteredViewModel()
        vm.onEvent(TeamSessionEvent.ActiveTeamChanged(session.clubKey, isHost = true))
        advanceUntilIdle()

        assertTrue(vm.state.isHost)
        assertEquals(0, squadRefreshes)
        assertEquals(0, exits)
    }

    @Test
    fun theRoleInAnotherTeamDoesNotTouchTheOpenSession() = runTest {
        val vm = enteredViewModel()
        vm.onEvent(TeamSessionEvent.ActiveTeamChanged("pt_common-gen5_222", isHost = false))
        advanceUntilIdle()

        assertTrue(LoginSessionStore.isCurrentUserHost)
        assertEquals(0, squadRefreshes)
    }

    @Test
    fun theSquadIsOnlyReloadedInsideAPersonalTeam() = runTest {
        val vm = viewModel()
        vm.onEvent(TeamSessionEvent.RefreshSquad)
        advanceUntilIdle()
        assertEquals(0, squadRefreshes)

        vm.onEvent(TeamSessionEvent.Enter(session))
        vm.onEvent(TeamSessionEvent.RefreshSquad)
        advanceUntilIdle()
        assertEquals(1, squadRefreshes)
    }

    private fun enteredViewModel(): TeamSessionViewModel {
        LoginSessionStore.currentSession = session
        return viewModel().also { it.onEvent(TeamSessionEvent.Enter(session)) }
    }

    private fun viewModel(): TeamSessionViewModel = TeamSessionViewModel(
        personalTeamExit = { exits++ },
        teamSwitcher = switcher,
        squadRefresher = { squadRefreshes++ },
    ).also { store.put("session", it) }

    private class FakeTeamSwitcher : PersonalTeamSwitcher {
        var choices =
            listOf(
                TeamChoice("pt_common-gen5_111", "Pro Clubs United", isActive = true),
                TeamChoice("pt_common-gen5_222", "Riverside FC", isActive = false),
            )
        var switchResult: Result<Unit> = Result.success(Unit)
        var switchGate: CompletableDeferred<Unit>? = null
        val switchedTo = mutableListOf<String>()
        var loads = 0

        override suspend fun teams(): Result<List<TeamChoice>> {
            loads++
            return Result.success(choices)
        }

        override suspend fun switchTo(teamId: String): Result<Unit> {
            switchedTo += teamId
            switchGate?.await()
            return switchResult
        }
    }
}
