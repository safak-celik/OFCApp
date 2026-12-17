package com.example.clubsrating.presentation.lineup

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.ViewModelStore
import com.example.clubsrating.analytics.AnalyticsRecorder
import com.example.clubsrating.analytics.FeatureAnalyticsEvent
import com.example.clubsrating.auth.LoginSession
import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import com.example.clubsrating.domain.repository.LineupException
import com.example.clubsrating.domain.repository.LineupFailure
import com.example.clubsrating.domain.repository.LineupPreset
import com.example.clubsrating.domain.repository.LineupRepository
import com.example.clubsrating.domain.repository.SavedLineup
import com.example.clubsrating.domain.repository.validate
import com.example.clubsrating.domain.repository.validateLineupName
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LineupViewModelTest {
    private val store = ViewModelStore()
    private val player = LineupPlayer("alex", "Alex", "ST")
    private val active = SavedLineup(LineupFormation.F_4_2_3_1_WIDE, mapOf(LineupPositionId.ST to player), revision = 10)
    private val preset = LineupPreset("standard", "Standard", SavedLineup(LineupFormation.F_4_3_3, active.assignments), 1, 1, "Alex", 1, "Alex")
    private val repository = FakeLineupRepository(active, preset)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
        LoginSessionStore.currentSession = LoginSession("Alex", true, "team-a")
    }

    @AfterTest
    fun tearDown() {
        store.clear()
        LoginSessionStore.clear()
        Snapshot.sendApplyNotifications()
        Dispatchers.resetMain()
    }

    @Test
    fun lineupInteractionsAreTrackedEvenWhenSaving() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            val vm = LineupViewModel(repository, LineupViewState.empty().copy(isSaving = true))
                .also { store.put("lineup", it) }
            vm.onEvent(LineupEvent.StartEditing)
            vm.onEvent(LineupEvent.ShareLineup)
            vm.onEvent(LineupEvent.SaveFormation)
            assertEquals(
                listOf(
                    FeatureAnalyticsEvent.LINEUP_EDIT_STARTED.value,
                    FeatureAnalyticsEvent.LINEUP_SHARE_INVOKED.value,
                    FeatureAnalyticsEvent.LINEUP_SAVE_CLICKED.value,
                ),
                recorder.events.map { it.first },
            )
            assertTrue(recorder.events.all { it.second == null })
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun viewingAPresetDoesNotActivateItAndMembersCannotWrite() = runTest {
        LoginSessionStore.currentSession = LoginSession("Sam", false, "team-a")
        val vm = viewModel()
        advanceUntilIdle()
        vm.onEvent(LineupEvent.OpenPreset(preset.id))
        assertEquals(preset.lineup.formation, vm.state.selectedFormation)
        assertEquals(preset.lineup.assignments, vm.state.fieldPositions)
        assertEquals(active, repository.active.value)
        vm.onEvent(LineupEvent.StartEditing)
        vm.onEvent(LineupEvent.ShowPresetNameDialog(LineupNameDialog.CREATE))
        vm.onEvent(LineupEvent.ActivatePreset)
        vm.onEvent(LineupEvent.DeletePreset)
        advanceUntilIdle()
        assertFalse(vm.state.isEditing)
        assertNull(vm.state.nameDialog)
        assertNull(vm.state.pendingAction)
        assertEquals(LineupFailure.FORBIDDEN, vm.state.libraryError)
        assertEquals(0, repository.writes)
    }

    @Test
    fun newVariantSavesFormationAndPlayersWithoutReplacingActiveLineup() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.setAvailablePlayers(listOf(player))
        vm.onEvent(LineupEvent.StartEditing)
        vm.onEvent(LineupEvent.ChangeFormation(LineupFormation.F_4_4_2_MID))
        vm.onEvent(LineupEvent.PositionClicked(LineupPositionId.LST))
        vm.onEvent(LineupEvent.PlayerSelected(player))
        vm.onEvent(LineupEvent.ShowPresetNameDialog(LineupNameDialog.CREATE))
        vm.onEvent(LineupEvent.ChangePresetName("  Offensiv  "))
        vm.onEvent(LineupEvent.SavePresetName)
        advanceUntilIdle()
        assertEquals("Offensiv", vm.state.viewedPreset?.name)
        assertEquals(LineupFormation.F_4_4_2_MID, vm.state.viewedPreset?.lineup?.formation)
        assertEquals(mapOf(LineupPositionId.LST to player), vm.state.viewedPreset?.lineup?.assignments)
        assertEquals(active, repository.active.value)
        assertFalse(vm.state.isEditing)
        assertNull(vm.state.nameDialog)
    }

    @Test
    fun updatesAndRenamesKeepTheSameIdAndNeverActivate() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onEvent(LineupEvent.OpenPreset(preset.id))
        vm.onEvent(LineupEvent.StartEditing)
        vm.onEvent(LineupEvent.ChangeFormation(LineupFormation.F_4_2_4))
        vm.onEvent(LineupEvent.SaveFormation)
        advanceUntilIdle()
        assertEquals(preset.id, vm.state.viewedPreset?.id)
        assertEquals(2L, vm.state.viewedPreset?.revision)
        vm.onEvent(LineupEvent.ShowPresetNameDialog(LineupNameDialog.RENAME))
        vm.onEvent(LineupEvent.ChangePresetName("Attacke"))
        vm.onEvent(LineupEvent.SavePresetName)
        advanceUntilIdle()
        assertEquals(preset.id, vm.state.viewedPreset?.id)
        assertEquals("Attacke", vm.state.viewedPreset?.name)
        assertEquals(3L, vm.state.viewedPreset?.revision)
        assertEquals(active, repository.active.value)
        assertEquals(1, repository.presets.value.size)
    }

    @Test
    fun openingAndCancellingDirtyEditorsRequireConfirmation() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onEvent(LineupEvent.StartEditing)
        vm.onEvent(LineupEvent.ChangeFormation(LineupFormation.F_4_2_4))
        vm.onEvent(LineupEvent.OpenPreset(preset.id))
        assertEquals(LineupPendingAction.Open(preset.id), vm.state.pendingAction)
        assertEquals(LineupFormation.F_4_2_4, vm.state.selectedFormation)
        vm.onEvent(LineupEvent.DismissPendingAction)
        assertTrue(vm.state.isEditing)
        vm.onEvent(LineupEvent.CancelEditing)
        assertEquals(LineupPendingAction.CancelEditing, vm.state.pendingAction)
        vm.onEvent(LineupEvent.DismissPendingAction)
        vm.onEvent(LineupEvent.OpenPreset(preset.id))
        vm.onEvent(LineupEvent.ConfirmPendingAction)
        assertEquals(preset.id, vm.state.viewedPreset?.id)
        assertFalse(vm.state.isEditing)
        assertEquals(active, repository.active.value)
    }

    @Test
    fun activationAndDeletionRequireConfirmationAndKeepStoredCopiesIndependent() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onEvent(LineupEvent.OpenPreset(preset.id))
        vm.onEvent(LineupEvent.ActivatePreset)
        assertEquals(active, repository.active.value)
        vm.onEvent(LineupEvent.ConfirmPendingAction)
        advanceUntilIdle()
        assertEquals(preset.lineup.formation, repository.active.value.formation)
        assertNull(vm.state.viewedPreset)
        vm.onEvent(LineupEvent.OpenPreset(preset.id))
        vm.onEvent(LineupEvent.DeletePreset)
        assertEquals(1, repository.presets.value.size)
        vm.onEvent(LineupEvent.ConfirmPendingAction)
        advanceUntilIdle()
        assertTrue(repository.presets.value.isEmpty())
        assertEquals(preset.lineup.formation, repository.active.value.formation)
    }

    @Test
    fun concurrentPresetUpdatesFailWithoutDiscardingTheDraft() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onEvent(LineupEvent.OpenPreset(preset.id))
        vm.onEvent(LineupEvent.StartEditing)
        vm.onEvent(LineupEvent.ChangeFormation(LineupFormation.F_4_2_4))
        repository.presets.value = listOf(preset.copy(name = "Changed by another host", revision = 2))
        advanceUntilIdle()
        vm.onEvent(LineupEvent.SaveFormation)
        advanceUntilIdle()
        assertEquals(LineupFailure.CONFLICT, vm.state.libraryError)
        assertTrue(vm.state.isEditing)
        assertEquals(LineupFormation.F_4_2_4, vm.state.selectedFormation)
        assertEquals(1L, vm.state.viewedPreset?.revision)
        assertEquals("Changed by another host", repository.presets.value.single().name)
    }

    @Test
    fun concurrentActiveUpdatesAreNotOverwrittenByAnOldDraftOrActivationDialog() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onEvent(LineupEvent.StartEditing)
        vm.onEvent(LineupEvent.ChangeFormation(LineupFormation.F_4_2_4))
        repository.active.value = active.copy(revision = 11)
        advanceUntilIdle()
        vm.onEvent(LineupEvent.SaveFormation)
        advanceUntilIdle()
        assertEquals(LineupFailure.CONFLICT, vm.state.libraryError)
        assertEquals(11L, repository.active.value.revision)
        vm.onEvent(LineupEvent.OpenPreset(preset.id))
        vm.onEvent(LineupEvent.ConfirmPendingAction)
        vm.onEvent(LineupEvent.ActivatePreset)
        repository.active.value = active.copy(revision = 12)
        advanceUntilIdle()
        vm.onEvent(LineupEvent.ConfirmPendingAction)
        advanceUntilIdle()
        assertEquals(LineupFailure.CONFLICT, vm.state.libraryError)
        assertEquals(12L, repository.active.value.revision)
    }

    @Test
    fun aPresetIsActivatedWithThePlayersTheRosterDoesNotListRightNow() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.setAvailablePlayers(emptyList())
        vm.onEvent(LineupEvent.OpenPreset(preset.id))
        assertEquals(preset.lineup.assignments, vm.state.fieldPositions)
        assertEquals(listOf("Alex"), vm.state.missingPlayerNames)
        vm.onEvent(LineupEvent.ActivatePreset)
        vm.onEvent(LineupEvent.ConfirmPendingAction)
        advanceUntilIdle()
        assertEquals(preset.lineup.assignments, repository.active.value.assignments)
        assertEquals(preset.lineup.assignments, repository.presets.value.single().lineup.assignments)
    }

    @Test
    fun savingKeepsAPlayerTheRosterDoesNotListRightNow() = runTest {
        val keeper = LineupPlayer("sam", "Sam", "GK")
        val vm = viewModel()
        advanceUntilIdle()
        vm.setAvailablePlayers(listOf(keeper))
        vm.onEvent(LineupEvent.StartEditing)
        vm.onEvent(LineupEvent.PositionClicked(LineupPositionId.GK))
        vm.onEvent(LineupEvent.PlayerSelected(keeper))
        vm.onEvent(LineupEvent.SaveFormation)
        advanceUntilIdle()
        assertEquals(mapOf(LineupPositionId.ST to player, LineupPositionId.GK to keeper), repository.active.value.assignments)
    }

    @Test
    fun aRosterArrivingWhileEditingDoesNotChangeTheDraft() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onEvent(LineupEvent.StartEditing)
        vm.setAvailablePlayers(emptyList())
        assertEquals(active.assignments, vm.state.fieldPositions)
        assertFalse(vm.state.hasUnsavedChanges)
        assertEquals(listOf("Alex"), vm.state.missingPlayerNames)
    }

    @Test
    fun theHostCanStillTakeAMissingPlayerOutOfTheLineup() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.setAvailablePlayers(emptyList())
        vm.onEvent(LineupEvent.StartEditing)
        vm.onEvent(LineupEvent.RemovePlayerFromPosition(LineupPositionId.ST))
        assertTrue(vm.state.hasUnsavedChanges)
        assertTrue(vm.state.missingPlayerNames.isEmpty())
        vm.onEvent(LineupEvent.SaveFormation)
        advanceUntilIdle()
        assertTrue(repository.active.value.assignments.isEmpty())
    }

    @Test
    fun theWarningDisappearsOnceTheRosterListsThePlayerAgain() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.setAvailablePlayers(emptyList())
        assertEquals(listOf("Alex"), vm.state.missingPlayerNames)
        vm.setAvailablePlayers(listOf(player))
        assertTrue(vm.state.missingPlayerNames.isEmpty())
        assertEquals(active.assignments, vm.state.fieldPositions)
    }

    @Test
    fun nobodyIsReportedMissingBeforeTheRosterHasLoaded() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(active.assignments, vm.state.fieldPositions)
        assertTrue(vm.state.missingPlayerNames.isEmpty())
    }

    @Test
    fun failedSavingKeepsTheNameAndDraftAndBlocksDuplicateRequestsWhileSaving() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onEvent(LineupEvent.StartEditing)
        vm.onEvent(LineupEvent.ShowPresetNameDialog(LineupNameDialog.CREATE))
        vm.onEvent(LineupEvent.ChangePresetName("New"))
        repository.saveGate = CompletableDeferred()
        vm.onEvent(LineupEvent.SavePresetName)
        vm.onEvent(LineupEvent.SavePresetName)
        vm.onEvent(LineupEvent.DismissPresetNameDialog)
        runCurrent()
        assertTrue(vm.state.isSaving)
        assertNotNull(vm.state.nameDialog)
        assertEquals(1, repository.writes)
        repository.saveGate?.complete(Result.failure(IllegalStateException("Offline")))
        advanceUntilIdle()
        assertFalse(vm.state.isSaving)
        assertTrue(vm.state.isEditing)
        assertEquals("New", vm.state.presetName)
        assertEquals(LineupFailure.UNAVAILABLE, vm.state.libraryError)
        assertEquals(active, repository.active.value)
    }

    @Test
    fun teamSwitchClearsSelectionRosterAndCancelsPendingWrites() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.setAvailablePlayers(listOf(player))
        vm.onEvent(LineupEvent.OpenPreset(preset.id))
        vm.onEvent(LineupEvent.StartEditing)
        vm.onEvent(LineupEvent.ShowPresetNameDialog(LineupNameDialog.CREATE))
        vm.onEvent(LineupEvent.ChangePresetName("Pending"))
        repository.saveGate = CompletableDeferred()
        vm.onEvent(LineupEvent.SavePresetName)
        runCurrent()
        repository.presets.value = emptyList()
        LoginSessionStore.currentSession = LoginSession("Sam", false, "team-b")
        Snapshot.sendApplyNotifications()
        advanceUntilIdle()
        assertNull(vm.state.viewedPreset)
        assertNull(vm.state.nameDialog)
        assertTrue(vm.state.availablePlayers.isEmpty())
        assertFalse(vm.state.isEditing)
        assertFalse(vm.state.isSaving)
        repository.saveGate?.complete(Result.success(Unit))
        advanceUntilIdle()
        assertTrue(repository.presets.value.isEmpty())
    }

    @Test
    fun staleTeamStateCannotBeSavedIntoANewHostSession() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onEvent(LineupEvent.StartEditing)
        LoginSessionStore.currentSession = LoginSession("Sam", true, "team-b")
        vm.onEvent(LineupEvent.SaveFormation)
        assertEquals(0, repository.writes)
    }

    @Test
    fun aLineupThatCouldNotBeLoadedIsReportedAndCanBeRetried() = runTest {
        repository.lineupError = AppFailureException(AppError.NO_INTERNET, "offline")
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(AppError.NO_INTERNET, vm.state.loadError)

        repository.lineupError = null
        vm.onEvent(LineupEvent.RetryLineup)
        advanceUntilIdle()

        assertNull(vm.state.loadError)
        assertEquals(active.assignments, vm.state.fieldPositions)
    }

    @Test
    fun emptyNamesDoNotWriteAndFailedLibraryLoadsCanBeRetried() = runTest {
        repository.observationError = IllegalStateException("Offline")
        val vm = viewModel()
        advanceUntilIdle()
        assertEquals(LineupFailure.UNAVAILABLE, vm.state.libraryError)
        repository.observationError = null
        vm.onEvent(LineupEvent.RetryPresets)
        advanceUntilIdle()
        assertEquals(listOf(preset), vm.state.presets)
        assertNull(vm.state.libraryError)
        vm.onEvent(LineupEvent.StartEditing)
        vm.onEvent(LineupEvent.ShowPresetNameDialog(LineupNameDialog.CREATE))
        vm.onEvent(LineupEvent.ChangePresetName("  "))
        vm.onEvent(LineupEvent.SavePresetName)
        assertEquals(LineupFailure.INVALID_NAME, vm.state.libraryError)
        assertEquals(0, repository.writes)
    }

    @Test
    fun validatesNamesAndAssignmentIntegrity() {
        assertEquals("Standard", validateLineupName("  Standard "))
        assertEquals(60, validateLineupName("a".repeat(60)).length)
        assertFailsWith<LineupException> { validateLineupName("   ") }
        assertFailsWith<LineupException> { validateLineupName("a".repeat(61)) }
        assertFailsWith<LineupException> {
            SavedLineup(LineupFormation.F_4_3_3, mapOf(LineupPositionId.LST to player)).validate()
        }
        assertFailsWith<LineupException> {
            SavedLineup(LineupFormation.F_4_3_3, mapOf(LineupPositionId.ST to player, LineupPositionId.LW to player)).validate()
        }
    }

    @Test
    fun formationSelectionUpdatesOnlyTheDraftAndDoesNotOpenAnyDialog() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onEvent(LineupEvent.StartEditing)
        vm.onEvent(LineupEvent.ChangeFormation(LineupFormation.F_4_3_3))
        assertEquals(LineupFormation.F_4_3_3, vm.state.selectedFormation)
        assertNull(vm.state.editorPanel)
        assertNull(vm.state.pendingAction)
        assertNull(vm.state.nameDialog)
        assertTrue(vm.state.isEditing)
        assertTrue(vm.state.hasUnsavedChanges)
        assertEquals(active, repository.active.value)
        assertEquals(0, repository.writes)
    }

    @Test
    fun theFormationCannotBeChangedOutsideTheEditor() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onEvent(LineupEvent.ChangeFormation(LineupFormation.F_4_2_4))
        assertEquals(active.formation, vm.state.selectedFormation)
        assertEquals(active.assignments, vm.state.fieldPositions)
    }

    @Test
    fun fillingAnEmptyPositionContinuesWithTheNextFreeOne() = runTest {
        val vm = editingWithEmptyField()
        assign(vm, LineupPositionId.GK, squad[0])
        assertEquals(LineupPositionId.LB, vm.state.positionAwaitingAssignment)
        vm.onEvent(LineupEvent.PlayerSelected(squad[1]))
        assertEquals(LineupPositionId.LCB, vm.state.positionAwaitingAssignment)
        assertEquals(mapOf(LineupPositionId.GK to squad[0], LineupPositionId.LB to squad[1]), vm.state.fieldPositions)
    }

    @Test
    fun positionsThatAreAlreadyFilledAreSkipped() = runTest {
        val vm = editingWithEmptyField()
        assign(vm, LineupPositionId.LB, squad[0])
        assign(vm, LineupPositionId.GK, squad[1])
        assertEquals(LineupPositionId.LCB, vm.state.positionAwaitingAssignment)
    }

    @Test
    fun afterTheLastPositionItContinuesAtTheStart() = runTest {
        val vm = editingWithEmptyField()
        assign(vm, active.formation.fieldPositions.last().positionId, squad[0])
        assertEquals(LineupPositionId.GK, vm.state.positionAwaitingAssignment)
    }

    @Test
    fun replacingAPlayerClosesTheSelection() = runTest {
        val vm = editingWithEmptyField()
        assign(vm, LineupPositionId.GK, squad[0])
        assign(vm, LineupPositionId.GK, squad[1])
        assertNull(vm.state.positionAwaitingAssignment)
        assertEquals(mapOf(LineupPositionId.GK to squad[1]), vm.state.fieldPositions)
    }

    @Test
    fun theSelectionClosesOnceTheLineupIsFull() = runTest {
        val vm = editingWithEmptyField()
        vm.onEvent(LineupEvent.PositionClicked(LineupPositionId.GK))
        squad.take(11).forEach { vm.onEvent(LineupEvent.PlayerSelected(it)) }
        assertEquals(11, vm.state.filledPositionCount)
        assertNull(vm.state.positionAwaitingAssignment)
    }

    @Test
    fun theSelectionClosesWhenNobodyIsLeftToAssign() = runTest {
        val vm = editingWithEmptyField(squad.take(2))
        assign(vm, LineupPositionId.GK, squad[0])
        vm.onEvent(LineupEvent.PlayerSelected(squad[1]))
        assertNull(vm.state.positionAwaitingAssignment)
    }

    private val squad = List(12) { LineupPlayer("player-$it", "Player $it", "") }

    private fun TestScope.editingWithEmptyField(players: List<LineupPlayer> = squad): LineupViewModel {
        repository.active.value = active.copy(assignments = emptyMap())
        val vm = viewModel()
        advanceUntilIdle()
        vm.setAvailablePlayers(players)
        vm.onEvent(LineupEvent.StartEditing)
        return vm
    }

    private fun assign(
        vm: LineupViewModel,
        position: LineupPositionId,
        player: LineupPlayer,
    ) {
        vm.onEvent(LineupEvent.PositionClicked(position))
        vm.onEvent(LineupEvent.PlayerSelected(player))
    }

    @Test
    fun saveMenuDoesNotWriteUntilADestinationIsChosenAndClosesBeforeTheNameDialog() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onEvent(LineupEvent.StartEditing)
        vm.onEvent(LineupEvent.OpenEditorPanel(LineupEditorPanel.SAVE))
        assertEquals(LineupEditorPanel.SAVE, vm.state.editorPanel)
        assertEquals(0, repository.writes)
        vm.onEvent(LineupEvent.CloseEditorPanel)
        assertTrue(vm.state.isEditing)
        assertEquals(0, repository.writes)
        vm.onEvent(LineupEvent.OpenEditorPanel(LineupEditorPanel.SAVE))
        vm.onEvent(LineupEvent.ShowPresetNameDialog(LineupNameDialog.CREATE))
        assertNull(vm.state.editorPanel)
        assertEquals(LineupNameDialog.CREATE, vm.state.nameDialog)
        assertEquals(0, repository.writes)
    }

    @Test
    fun switchingFromTheLineupSheetStillConfirmsUnsavedChanges() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onEvent(LineupEvent.StartEditing)
        vm.onEvent(LineupEvent.ChangeFormation(LineupFormation.F_4_2_4))
        vm.onEvent(LineupEvent.OpenEditorPanel(LineupEditorPanel.PRESETS))
        vm.onEvent(LineupEvent.OpenPreset(preset.id))
        assertNull(vm.state.editorPanel)
        assertEquals(LineupPendingAction.Open(preset.id), vm.state.pendingAction)
        assertTrue(vm.state.isEditing)
        assertEquals(LineupFormation.F_4_2_4, vm.state.selectedFormation)
    }

    @Test
    fun membersCanOpenLineupSelectionButNotEditingOrManagementSheets() = runTest {
        LoginSessionStore.currentSession = LoginSession("Sam", false, "team-a")
        val vm = viewModel()
        advanceUntilIdle()
        vm.onEvent(LineupEvent.OpenEditorPanel(LineupEditorPanel.PRESETS))
        assertEquals(LineupEditorPanel.PRESETS, vm.state.editorPanel)
        vm.onEvent(LineupEvent.CloseEditorPanel)
        listOf(LineupEditorPanel.SAVE, LineupEditorPanel.OPTIONS).forEach {
            vm.onEvent(LineupEvent.OpenEditorPanel(it))
            assertNull(vm.state.editorPanel)
        }
        assertEquals(0, repository.writes)
    }

    @Test
    fun incomingPresetUpdatesDoNotDismissManagementAndRefreshAfterClosingIt() = runTest {
        val vm = viewModel()
        advanceUntilIdle()
        vm.onEvent(LineupEvent.OpenPreset(preset.id))
        vm.onEvent(LineupEvent.OpenEditorPanel(LineupEditorPanel.OPTIONS))
        val updated = preset.copy(name = "Updated remotely", revision = 2)
        repository.presets.value = listOf(updated)
        advanceUntilIdle()
        assertEquals(LineupEditorPanel.OPTIONS, vm.state.editorPanel)
        assertEquals(preset, vm.state.viewedPreset)
        vm.onEvent(LineupEvent.CloseEditorPanel)
        assertNull(vm.state.editorPanel)
        assertEquals(updated, vm.state.viewedPreset)
    }

    private fun viewModel() = LineupViewModel(repository).also { store.put("lineup", it) }
}

private class FakeLineupRepository(active: SavedLineup, preset: LineupPreset) : LineupRepository {
    val active = MutableStateFlow(active)
    val presets = MutableStateFlow(listOf(preset))
    var writes = 0
    var saveGate: CompletableDeferred<Result<Unit>>? = null
    var observationError: Throwable? = null
    var lineupError: Throwable? = null

    override fun observeLineup() = lineupError?.let { flowOf(Result.failure<SavedLineup>(it)) }
        ?: active.map { Result.success(it) }
    override fun observeVisibility() = MutableStateFlow(Result.success(false))
    override fun observePresets() = observationError?.let { flowOf(Result.failure<List<LineupPreset>>(it)) }
        ?: presets.map { Result.success(it) }
    override suspend fun setVisibility(isPublic: Boolean) = Result.success(Unit)

    override suspend fun saveLineup(
        clubId: String,
        lineup: SavedLineup,
    ): Result<SavedLineup> {
        writes++
        return if (lineup.revision != active.value.revision) {
            Result.failure(LineupException(LineupFailure.CONFLICT))
        } else {
            val saved = lineup.copy(revision = lineup.revision + 1)
            active.value = saved
            Result.success(saved)
        }
    }

    override suspend fun savePreset(
        clubId: String,
        name: String,
        lineup: SavedLineup,
        existing: LineupPreset?,
    ): Result<LineupPreset> {
        writes++
        saveGate?.await()?.exceptionOrNull()?.let { return Result.failure(it) }
        if (existing != null && presets.value.find { it.id == existing.id }?.revision != existing.revision) {
            return Result.failure(LineupException(LineupFailure.CONFLICT))
        }
        val saved = LineupPreset(
            id = existing?.id ?: "new-$writes",
            name = validateLineupName(name),
            lineup = lineup.copy(revision = 0),
            revision = (existing?.revision ?: 0) + 1,
            createdAt = existing?.createdAt ?: 1,
            createdBy = existing?.createdBy ?: "Alex",
            updatedAt = 2,
            updatedBy = "Alex",
        )
        presets.value = presets.value.filterNot { it.id == saved.id } + saved
        return Result.success(saved)
    }

    override suspend fun deletePreset(
        clubId: String,
        preset: LineupPreset,
    ): Result<Unit> {
        writes++
        presets.value = presets.value.filterNot { it.id == preset.id }
        return Result.success(Unit)
    }
}
