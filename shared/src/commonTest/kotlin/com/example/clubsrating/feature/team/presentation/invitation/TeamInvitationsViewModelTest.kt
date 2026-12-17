package com.example.clubsrating.feature.team.presentation.invitation

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModelStore
import com.example.clubsrating.analytics.AnalyticsRecorder
import com.example.clubsrating.analytics.TeamAnalyticsEvent
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import com.example.clubsrating.feature.team.domain.invitation.InvitationTarget
import com.example.clubsrating.feature.team.domain.invitation.TeamInvitationException
import com.example.clubsrating.feature.team.presentation.FakeEaClubDirectory
import com.example.clubsrating.feature.team.presentation.FakeInvitationRepository
import com.example.clubsrating.feature.team.presentation.TEAM_ID
import com.example.clubsrating.feature.team.presentation.TEAM_NAME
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
class TeamInvitationsViewModelTest {
    private val store = ViewModelStore()
    private val repository = FakeInvitationRepository()
    private val directory = FakeEaClubDirectory()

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
    fun anInvitationThatFailsWithoutConnectionIsReportedWithThatReason() = runTest {
        repository.createResult = Result.failure(AppFailureException(AppError.NO_INTERNET, "offline"))
        val vm = loaded()
        vm.onEvent(TeamInvitationsEvent.CreateFor("p1", "Alex"))
        advanceUntilIdle()
        assertEquals(InvitationMessage.ERROR, vm.state.message)
        assertEquals(AppError.NO_INTERNET, vm.state.failure?.error)
    }

    @Test
    fun aRevocationThatFailsIsReported() = runTest {
        repository.revokeResult = Result.failure(AppFailureException(AppError.TIMEOUT, "slow"))
        val vm = loaded()
        vm.onEvent(TeamInvitationsEvent.Revoke("inv-1"))
        advanceUntilIdle()
        assertEquals(AppError.TIMEOUT, vm.state.failure?.error)
        assertFalse(vm.state.isBusy)
    }

    @Test
    fun dismissingTheErrorClearsMessageAndFailure() = runTest {
        repository.createResult = Result.failure(IllegalStateException("broken"))
        val vm = loaded()
        vm.onEvent(TeamInvitationsEvent.CreateFor("p1", "Alex"))
        advanceUntilIdle()

        vm.onEvent(TeamInvitationsEvent.DismissError)

        assertNull(vm.state.message)
        assertNull(vm.state.failure)
    }

    @Test
    fun loadShowsTheRoster() = runTest {
        val vm = loaded()
        assertEquals(repository.roster, vm.state.roster)
        assertFalse(vm.state.isLoading)
        assertEquals(TEAM_NAME, vm.state.teamName)
    }

    @Test
    fun theEaPlayersAreOfferedRightAfterLoading() = runTest {
        val vm = loaded()
        assertEquals(listOf("Sam", "Kim"), vm.state.eaImport?.candidates)
        assertEquals(setOf("Sam", "Kim"), vm.state.eaImport?.selected)
        assertNull(vm.state.message)
    }

    @Test
    fun nothingNewOnEaStaysSilentWhenOfferedAutomatically() = runTest {
        directory.players = Result.success(listOf("alex"))
        val vm = loaded()
        assertNull(vm.state.eaImport)
        assertNull(vm.state.message)
    }

    @Test
    fun invitingAPlayerShowsTheCodeUntilDismissed() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            val vm = loaded()
            vm.onEvent(TeamInvitationsEvent.CreateFor("p1", "Alex"))
            advanceUntilIdle()

            assertEquals(listOf<InvitationTarget>(InvitationTarget.ExistingPlayer("p1")), repository.created)
            assertEquals("ABCDE23456", vm.state.createdInvitation?.code)
            assertEquals("Alex", vm.state.createdForPlayer)
            assertEquals(
                listOf<Pair<String, Map<String, Any>?>>(TeamAnalyticsEvent.INVITATION_CREATED.value to mapOf("kind" to "existing_player")),
                recorder.events,
            )

            vm.onEvent(TeamInvitationsEvent.DismissCode)
            assertNull(vm.state.createdInvitation)
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun rejectedInvitationShowsTheReason() = runTest {
        repository.createResult = Result.failure(TeamInvitationException.PlayerExists())
        val vm = loaded()
        vm.onEvent(TeamInvitationsEvent.CreateFor("p1", "Alex"))
        advanceUntilIdle()
        assertEquals(InvitationMessage.PLAYER_EXISTS, vm.state.message)
        assertFalse(vm.state.isBusy)
    }

    @Test
    fun eaImportOffersOnlyMissingPlayersAndImportsTheSelection() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            val vm = loaded()
            vm.onEvent(TeamInvitationsEvent.LoadEaPlayers)
            advanceUntilIdle()
            assertEquals(listOf("Sam", "Kim"), vm.state.eaImport?.candidates)
            assertEquals(setOf("Sam", "Kim"), vm.state.eaImport?.selected)

            vm.onEvent(TeamInvitationsEvent.ToggleEaPlayer("Kim"))
            vm.onEvent(TeamInvitationsEvent.ConfirmEaImport)
            advanceUntilIdle()

            assertEquals(listOf(listOf("Sam")), repository.imported)
            assertEquals(1, vm.state.importedCount)
            assertNull(vm.state.eaImport)
            assertTrue(vm.state.roster.players.any { it.name == "Sam" })
            assertEquals(
                listOf<Pair<String, Map<String, Any>?>>(TeamAnalyticsEvent.EA_PLAYERS_IMPORTED.value to mapOf("count" to 1)),
                recorder.events,
            )
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun eaImportExplainsWhenThereIsNothingToImport() = runTest {
        directory.players = Result.success(listOf("alex"))
        val vm = loaded()
        vm.onEvent(TeamInvitationsEvent.LoadEaPlayers)
        advanceUntilIdle()
        assertEquals(InvitationMessage.EA_NOTHING_NEW, vm.state.message)

        directory.players = Result.failure(IllegalStateException("EA 403"))
        vm.onEvent(TeamInvitationsEvent.LoadEaPlayers)
        advanceUntilIdle()
        assertEquals(InvitationMessage.EA_UNAVAILABLE, vm.state.message)
    }

    @Test
    fun teamWithoutEaClubCannotImport() = runTest {
        val vm = loaded(teamId = "team_without_ea_club")
        vm.onEvent(TeamInvitationsEvent.LoadEaPlayers)
        advanceUntilIdle()
        assertEquals(InvitationMessage.EA_UNAVAILABLE, vm.state.message)
    }

    @Test
    fun revokingReloadsTheRoster() = runTest {
        val vm = loaded()
        val loadsBefore = repository.rosterLoads
        vm.onEvent(TeamInvitationsEvent.Revoke("inv-1"))
        advanceUntilIdle()
        assertEquals(loadsBefore + 1, repository.rosterLoads)
        assertFalse(vm.state.isBusy)
    }

    private fun TestScope.loaded(teamId: String = TEAM_ID): TeamInvitationsViewModel {
        val vm = TeamInvitationsViewModel(repository, directory).also { store.put("invitations", it) }
        vm.onEvent(TeamInvitationsEvent.Load(teamId, TEAM_NAME))
        advanceUntilIdle()
        return vm
    }
}
