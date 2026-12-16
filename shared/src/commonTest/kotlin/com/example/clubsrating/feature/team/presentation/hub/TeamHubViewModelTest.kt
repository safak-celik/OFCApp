package com.example.clubsrating.feature.team.presentation.hub

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModelStore
import com.example.clubsrating.analytics.AnalyticsRecorder
import com.example.clubsrating.analytics.TeamAnalyticsEvent
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import com.example.clubsrating.feature.team.presentation.FakeActiveTeamRepository
import com.example.clubsrating.feature.team.presentation.FakeMembershipRepository
import com.example.clubsrating.feature.team.presentation.TEAM_ID
import com.example.clubsrating.feature.team.presentation.hostMembership
import com.example.clubsrating.feature.team.presentation.memberMembership
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TeamHubViewModelTest {
    private val store = ViewModelStore()
    private val memberships = FakeMembershipRepository(Result.success(listOf(hostMembership, memberMembership)))
    private val activeTeam = FakeActiveTeamRepository(active = hostMembership)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        store.clear()
        Snapshot.sendApplyNotifications()
        Dispatchers.resetMain()
    }

    @Test
    fun aListThatCannotBeLoadedIsReportedWithItsReason() = runTest {
        memberships.teamsResult = Result.failure(AppFailureException(AppError.NO_INTERNET, "offline"))
        val vm = refreshed()
        assertEquals(AppError.NO_INTERNET, vm.state.failure?.error)
    }

    @Test
    fun aFailedSwitchIsStillReportedAfterTheTeamsReloaded() = runTest {
        val vm = refreshed()
        activeTeam.selectFailure = AppFailureException(AppError.TIMEOUT, "slow")
        vm.onEvent(TeamHubEvent.Select(memberMembership.teamId))
        advanceUntilIdle()
        assertEquals(AppError.TIMEOUT, vm.state.failure?.error)
    }

    @Test
    fun dismissingTheErrorKeepsTheRetryAvailable() = runTest {
        memberships.teamsResult = Result.failure(IllegalStateException("offline"))
        val vm = refreshed()

        vm.onEvent(TeamHubEvent.DismissError)

        assertNull(vm.state.failure)
        assertTrue(vm.state.hasError)
    }

    @Test
    fun refreshShowsAllTeamsAndMarksTheActiveOne() = runTest {
        val vm = refreshed()
        assertEquals(listOf(hostMembership, memberMembership), vm.state.teams)
        assertEquals(TEAM_ID, vm.state.activeTeamId)
        assertFalse(vm.state.isLoading)
        assertFalse(vm.state.hasError)
    }

    @Test
    fun failedLoadingCanBeRetried() = runTest {
        memberships.teamsResult = Result.failure(IllegalStateException("offline"))
        val vm = refreshed()
        assertTrue(vm.state.hasError)
        assertFalse(vm.state.isLoading)

        memberships.teamsResult = Result.success(listOf(hostMembership))
        vm.onEvent(TeamHubEvent.Refresh)
        advanceUntilIdle()
        assertFalse(vm.state.hasError)
        assertEquals(listOf(hostMembership), vm.state.teams)
    }

    @Test
    fun selectingAnotherTeamSwitchesAndIsTracked() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            val vm = refreshed()
            vm.onEvent(TeamHubEvent.Select(memberMembership.teamId))
            assertTrue(vm.state.isSwitching)
            advanceUntilIdle()

            assertEquals(memberMembership.teamId, vm.state.activeTeamId)
            assertFalse(vm.state.isSwitching)
            assertEquals(
                listOf<Pair<String, Map<String, Any>?>>(TeamAnalyticsEvent.TEAM_SELECTED.value to mapOf("source" to "team_hub")),
                recorder.events,
            )
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun selectingTheActiveTeamDoesNothing() = runTest {
        val vm = refreshed()
        vm.onEvent(TeamHubEvent.Select(TEAM_ID))
        advanceUntilIdle()
        assertTrue(activeTeam.selected.isEmpty())
    }

    @Test
    fun failedSwitchReloadsTheTeamsAndKeepsTheActiveTeam() = runTest {
        val vm = refreshed()
        activeTeam.selectFailure = IllegalStateException("membership gone")
        vm.onEvent(TeamHubEvent.Select(memberMembership.teamId))
        advanceUntilIdle()

        assertEquals(TEAM_ID, vm.state.activeTeamId)
        assertFalse(vm.state.isSwitching)
        assertTrue(vm.state.hasError)
        assertEquals(listOf(hostMembership, memberMembership), vm.state.teams)
        assertEquals(2, memberships.loads)
    }

    private fun TestScope.refreshed(): TeamHubViewModel {
        val vm = TeamHubViewModel(memberships, activeTeam).also { store.put("hub", it) }
        vm.onEvent(TeamHubEvent.Refresh)
        advanceUntilIdle()
        return vm
    }
}
