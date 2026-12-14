package com.example.ofcapp.feature.team.presentation.invitation

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModelStore
import com.example.ofcapp.analytics.AnalyticsRecorder
import com.example.ofcapp.analytics.TeamAnalyticsEvent
import com.example.ofcapp.feature.team.domain.invitation.InvitationTarget
import com.example.ofcapp.feature.team.domain.invitation.TeamInvitationException
import com.example.ofcapp.feature.team.presentation.FakeEaClubDirectory
import com.example.ofcapp.feature.team.presentation.FakeInvitationRepository
import com.example.ofcapp.feature.team.presentation.TEAM_ID
import com.example.ofcapp.feature.team.presentation.TEAM_NAME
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
    fun loadShowsTheRoster() = runTest {
        val vm = loaded()
        assertEquals(repository.roster, vm.state.roster)
        assertFalse(vm.state.isLoading)
        assertEquals(TEAM_NAME, vm.state.teamName)
    }

    @Test
    fun newPlayerGetsACodeThatIsShownUntilDismissed() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            val vm = loaded()
            vm.onEvent(TeamInvitationsEvent.NewPlayerNameChanged("  Sam "))
            vm.onEvent(TeamInvitationsEvent.AddPlayer)
            advanceUntilIdle()

            assertEquals(listOf<InvitationTarget>(InvitationTarget.NewPlayer("Sam")), repository.created)
            assertEquals("ABCDE23456", vm.state.createdInvitation?.code)
            assertEquals("Sam", vm.state.createdForPlayer)
            assertEquals("", vm.state.newPlayerName)
            assertEquals(
                listOf<Pair<String, Map<String, Any>?>>(TeamAnalyticsEvent.INVITATION_CREATED.value to mapOf("kind" to "new_player")),
                recorder.events,
            )

            vm.onEvent(TeamInvitationsEvent.DismissCode)
            assertNull(vm.state.createdInvitation)
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun blankPlayerNameCreatesNothing() = runTest {
        val vm = loaded()
        vm.onEvent(TeamInvitationsEvent.NewPlayerNameChanged("   "))
        vm.onEvent(TeamInvitationsEvent.AddPlayer)
        advanceUntilIdle()
        assertTrue(repository.created.isEmpty())
    }

    @Test
    fun existingPlayerIsInvitedByProfileAndKeepsTheTypedName() = runTest {
        val vm = loaded()
        vm.onEvent(TeamInvitationsEvent.NewPlayerNameChanged("Kim"))
        vm.onEvent(TeamInvitationsEvent.CreateFor("p1", "Alex"))
        advanceUntilIdle()

        assertEquals(listOf<InvitationTarget>(InvitationTarget.ExistingPlayer("p1")), repository.created)
        assertEquals("Alex", vm.state.createdForPlayer)
        assertEquals("Kim", vm.state.newPlayerName)
    }

    @Test
    fun rejectedInvitationShowsTheReason() = runTest {
        repository.createResult = Result.failure(TeamInvitationException.PlayerExists())
        val vm = loaded()
        vm.onEvent(TeamInvitationsEvent.NewPlayerNameChanged("Alex"))
        vm.onEvent(TeamInvitationsEvent.AddPlayer)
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
        val vm = loaded(teamId = "demo_team")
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
