package com.example.clubsrating.feature.team.presentation.details

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModelStore
import com.example.clubsrating.analytics.AnalyticsRecorder
import com.example.clubsrating.analytics.TeamAnalyticsEvent
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import com.example.clubsrating.feature.team.domain.management.TeamManagementException
import com.example.clubsrating.feature.team.domain.management.TeamMember
import com.example.clubsrating.feature.team.domain.model.TeamRole
import com.example.clubsrating.feature.team.presentation.FakeActiveTeamRepository
import com.example.clubsrating.feature.team.presentation.FakeTeamManagementRepository
import com.example.clubsrating.feature.team.presentation.TEAM_ID
import com.example.clubsrating.feature.team.presentation.TEAM_NAME
import com.example.clubsrating.feature.team.presentation.hostMembership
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
class TeamDetailsViewModelTest {
    private val store = ViewModelStore()
    private val self = TeamMember("a", "Alex", TeamRole.HOST, isSelf = true)
    private val sam = TeamMember("b", "Sam", TeamRole.MEMBER, isSelf = false)
    private val repository = FakeTeamManagementRepository(listOf(self, sam))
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
    fun aRoleChangeThatFailsIsReportedWithItsReason() = runTest {
        repository.operationResult = Result.failure(AppFailureException(AppError.SERVER_UNAVAILABLE, "down"))
        val vm = loaded()
        vm.onEvent(TeamDetailsEvent.Promote(sam))
        advanceUntilIdle()
        assertEquals(TeamDetailsMessage.ERROR, vm.state.message)
        assertEquals(AppError.SERVER_UNAVAILABLE, vm.state.failure?.error)
    }

    @Test
    fun aTechnicalFailureClosesTheConfirmationSoTheErrorSheetCanOpen() = runTest {
        repository.operationResult = Result.failure(AppFailureException(AppError.NO_INTERNET, "offline"))
        val vm = loaded()
        vm.onEvent(TeamDetailsEvent.RequestRemove(sam))
        vm.onEvent(TeamDetailsEvent.Confirm)
        advanceUntilIdle()
        assertNull(vm.state.pending)
        assertFalse(vm.state.isBusy)
    }

    @Test
    fun dismissingTheErrorClearsMessageAndFailure() = runTest {
        repository.operationResult = Result.failure(IllegalStateException("broken"))
        val vm = loaded()
        vm.onEvent(TeamDetailsEvent.Promote(sam))
        advanceUntilIdle()

        vm.onEvent(TeamDetailsEvent.DismissError)

        assertNull(vm.state.message)
        assertNull(vm.state.failure)
    }

    @Test
    fun loadShowsMembersAndTheOwnHostRole() = runTest {
        val vm = loaded()
        assertEquals(listOf(self, sam), vm.state.members)
        assertTrue(vm.state.isHost)
        assertFalse(vm.state.isLoading)

        repository.members = listOf(self.copy(role = TeamRole.MEMBER), sam)
        val member = loaded(key = "member")
        assertFalse(member.state.isHost)
    }

    @Test
    fun roleChangesAreSentAndTrackedWithTheNewRole() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            val vm = loaded()
            vm.onEvent(TeamDetailsEvent.Promote(sam))
            advanceUntilIdle()
            vm.onEvent(TeamDetailsEvent.Demote(sam))
            advanceUntilIdle()

            assertEquals(listOf("role:b:HOST", "role:b:MEMBER"), repository.calls)
            assertEquals(
                listOf<Pair<String, Map<String, Any>?>>(
                    TeamAnalyticsEvent.MEMBER_ROLE_CHANGED.value to mapOf("role" to "host"),
                    TeamAnalyticsEvent.MEMBER_ROLE_CHANGED.value to mapOf("role" to "player"),
                ),
                recorder.events,
            )
            // The own active membership is re-read so a changed role reaches the app.
            assertEquals(listOf(TEAM_ID, TEAM_ID), activeTeam.selected)
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun removingAMemberWaitsForConfirmation() = runTest {
        val vm = loaded()
        vm.onEvent(TeamDetailsEvent.RequestRemove(sam))
        assertEquals(PendingConfirmation.RemoveMember(sam), vm.state.pending)
        vm.onEvent(TeamDetailsEvent.Cancel)
        assertNull(vm.state.pending)
        assertTrue(repository.calls.isEmpty())

        vm.onEvent(TeamDetailsEvent.RequestRemove(sam))
        vm.onEvent(TeamDetailsEvent.Confirm)
        advanceUntilIdle()
        assertEquals(listOf("remove:b"), repository.calls)
        assertNull(vm.state.pending)
        assertFalse(vm.state.isTeamClosed)
    }

    @Test
    fun leavingClosesTheTeamAndDropsItAsActiveTeam() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            val vm = loaded()
            vm.onEvent(TeamDetailsEvent.RequestLeave)
            vm.onEvent(TeamDetailsEvent.Confirm)
            advanceUntilIdle()

            assertEquals(listOf("leave:$TEAM_ID"), repository.calls)
            assertTrue(vm.state.isTeamClosed)
            assertNull(activeTeam.activeTeam.value)
            assertEquals(listOf(TeamAnalyticsEvent.TEAM_LEFT.value), recorder.events.map { it.first })

            vm.onEvent(TeamDetailsEvent.ConsumeTeamClosed)
            assertFalse(vm.state.isTeamClosed)
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun deletingSendsTheTypedTeamName() = runTest {
        val vm = loaded()
        vm.onEvent(TeamDetailsEvent.RequestDelete)
        vm.onEvent(TeamDetailsEvent.DeleteConfirmNameChanged(TEAM_NAME))
        vm.onEvent(TeamDetailsEvent.Confirm)
        advanceUntilIdle()

        assertEquals(listOf("delete:$TEAM_ID:$TEAM_NAME"), repository.calls)
        assertTrue(vm.state.isTeamClosed)
    }

    @Test
    fun lastHostCannotLeave() = runTest {
        repository.operationResult = Result.failure(TeamManagementException.LastHost())
        val vm = loaded()
        vm.onEvent(TeamDetailsEvent.RequestLeave)
        vm.onEvent(TeamDetailsEvent.Confirm)
        advanceUntilIdle()

        assertEquals(TeamDetailsMessage.LAST_HOST, vm.state.message)
        assertFalse(vm.state.isBusy)
        assertFalse(vm.state.isTeamClosed)
        assertEquals(hostMembership, activeTeam.activeTeam.value)
    }

    @Test
    fun removingTheFounderClosesTheDialogAndExplainsWhy() = runTest {
        repository.operationResult = Result.failure(TeamManagementException.FounderProtected())
        val vm = loaded()
        vm.onEvent(TeamDetailsEvent.RequestRemove(vm.state.members.first { !it.isSelf }))
        vm.onEvent(TeamDetailsEvent.Confirm)
        advanceUntilIdle()

        assertEquals(TeamDetailsMessage.FOUNDER_PROTECTED, vm.state.message)
        assertEquals(null, vm.state.pending)
        assertFalse(vm.state.isBusy)
    }

    private fun TestScope.loaded(key: String = "details"): TeamDetailsViewModel {
        val vm = TeamDetailsViewModel(repository, activeTeam).also { store.put(key, it) }
        vm.onEvent(TeamDetailsEvent.Load(TEAM_ID, TEAM_NAME))
        advanceUntilIdle()
        return vm
    }
}
