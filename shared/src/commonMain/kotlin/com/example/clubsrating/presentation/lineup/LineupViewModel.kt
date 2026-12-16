package com.example.clubsrating.presentation.lineup

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.viewModelScope
import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.AnalyticsParamKey
import com.example.clubsrating.analytics.FeatureAnalyticsEvent
import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.domain.repository.LineupException
import com.example.clubsrating.domain.repository.LineupFailure
import com.example.clubsrating.domain.repository.LineupPreset
import com.example.clubsrating.domain.repository.LineupRepository
import com.example.clubsrating.domain.repository.SavedLineup
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class LineupViewModel(private val repository: LineupRepository, initialState: LineupViewState = LineupViewState.empty()) :
    BaseViewModel<LineupViewState, LineupEvent>(initialState = initialState) {
    private var activeLineup: SavedLineup? = null
    private var rosterLoaded = false
    private var operation: Job? = null
    private var visibilityOperation: Job? = null
    private var presetsJob: Job? = null
    private var activationRevision: Long = 0
    private var sessionGeneration = 0
    private var observedSession = LoginSessionStore.currentSession

    init {
        observeSession()
    }

    override fun onEvent(event: LineupEvent) {
        when (event) {
            LineupEvent.StartEditing -> AnalyticsManager.logEvent(FeatureAnalyticsEvent.LINEUP_EDIT_STARTED)
            LineupEvent.ShareLineup -> AnalyticsManager.logEvent(FeatureAnalyticsEvent.LINEUP_SHARE_INVOKED)
            LineupEvent.SaveFormation -> AnalyticsManager.logEvent(FeatureAnalyticsEvent.LINEUP_SAVE_CLICKED)
            else -> Unit
        }
        if (event == LineupEvent.ShareLineupFinished) {
            updateState { copy(isSharingLineup = false) }
            return
        }
        if (state.isSaving) return
        when (event) {
            is LineupEvent.ChangeStrikerFilter -> {
                if (ensureEditable()) updateState { copy(strikerFilter = event.filter) }
            }
            is LineupEvent.ChangeFormation -> {
                if (!ensureEditable()) return
                val positions = event.formation.fieldPositions.map { it.positionId }.toSet()
                updateState {
                    copy(
                        selectedFormation = event.formation,
                        fieldPositions = fieldPositions.filterKeys { it in positions },
                        positionAwaitingAssignment = null,
                        errorMessage = null,
                    )
                }
            }
            is LineupEvent.PositionClicked -> {
                if (ensureEditable()) updateState { copy(positionAwaitingAssignment = event.positionId, errorMessage = null) }
            }
            is LineupEvent.PlayerSelected -> assignPlayer(event.player)
            is LineupEvent.RemovePlayerFromPosition -> {
                if (ensureEditable()) {
                    updateState { copy(fieldPositions = fieldPositions - event.positionId, positionAwaitingAssignment = null) }
                }
            }
            LineupEvent.StartEditing -> startEditing()
            LineupEvent.ShareLineup -> {
                if (state.isHost && !state.isSharingLineup) {
                    updateState { copy(shareRequestId = shareRequestId + 1, isSharingLineup = true) }
                }
            }
            LineupEvent.CancelEditing -> requestAction(LineupPendingAction.CancelEditing)
            LineupEvent.SaveFormation -> saveFormation()
            is LineupEvent.SetVisibility -> setVisibility(event.isPublic)
            LineupEvent.DismissPlayerSelection -> updateState { copy(positionAwaitingAssignment = null) }
            is LineupEvent.OpenPreset -> requestAction(LineupPendingAction.Open(event.presetId))
            is LineupEvent.ShowPresetNameDialog -> showNameDialog(event.dialog)
            is LineupEvent.ChangePresetName -> updateState { copy(presetName = event.name) }
            LineupEvent.SavePresetName -> saveNamedPreset()
            LineupEvent.DismissPresetNameDialog -> updateState { copy(nameDialog = null, libraryError = null) }
            LineupEvent.ActivatePreset -> {
                if (ensureHost() && state.viewedPreset != null && !state.isEditing) {
                    activationRevision = activeLineup?.revision ?: 0
                    updateState { copy(pendingAction = LineupPendingAction.Activate, editorPanel = null) }
                }
            }
            LineupEvent.DeletePreset -> {
                if (ensureHost() && state.viewedPreset != null && !state.isEditing) {
                    updateState { copy(pendingAction = LineupPendingAction.Delete, editorPanel = null) }
                }
            }
            LineupEvent.ConfirmPendingAction -> confirmAction()
            LineupEvent.DismissPendingAction -> updateState { copy(pendingAction = null) }
            LineupEvent.RetryPresets -> {
                if (!state.isLibraryEnabled) return
                presetsJob?.cancel()
                updateState { copy(isLoadingPresets = true, libraryError = null) }
                presetsJob = viewModelScope.launch { observePresets() }
            }
            is LineupEvent.OpenEditorPanel -> {
                val allowed = when (event.panel) {
                    LineupEditorPanel.PRESETS -> state.isLibraryEnabled
                    LineupEditorPanel.SAVE -> ensureEditable()
                    LineupEditorPanel.OPTIONS -> ensureHost()
                }
                if (allowed) updateState { copy(editorPanel = event.panel) }
            }
            LineupEvent.CloseEditorPanel -> {
                if (!state.isEditing && state.viewedPreset != null) {
                    openPreset(state.presets.firstOrNull { it.id == state.viewedPreset?.id })
                } else {
                    updateState { copy(editorPanel = null) }
                }
            }
        }
    }

    fun setAvailablePlayers(players: List<LineupPlayer>) {
        rosterLoaded = true
        val normalized = players.distinctBy { it.id }.sortedBy { it.name.lowercase() }
        updateState { copy(availablePlayers = normalized) }
        if (!state.isEditing) {
            displayLineup(state.viewedPreset?.lineup ?: activeLineup)
        } else {
            val ids = normalized.map { it.id }.toSet()
            updateState {
                val missing = fieldPositions.values.filter { it.id !in ids }.map { it.name }
                copy(
                    fieldPositions = fieldPositions.filterValues { it.id in ids },
                    missingPlayerNames = (missingPlayerNames + missing).distinct(),
                )
            }
        }
    }

    private fun observeSession() {
        viewModelScope.launch {
            var club = LoginSessionStore.currentClubKey
            snapshotFlow { LoginSessionStore.currentSession }.collectLatest { session ->
                observedSession = session
                sessionGeneration++
                operation?.cancel()
                visibilityOperation?.cancel()
                presetsJob?.cancel()
                activeLineup = null
                if (club != session?.clubKey) rosterLoaded = false
                val players = if (club == session?.clubKey) state.availablePlayers else emptyList()
                club = session?.clubKey.orEmpty()
                updateState {
                    LineupViewState.empty().copy(
                        availablePlayers = players,
                        currentPlayerName = session?.playerName.orEmpty(),
                        isHost = session?.isHost == true,
                        isLibraryEnabled = session != null,
                        isLoadingPresets = session != null,
                        isLoading = session != null,
                    )
                }
                if (session == null) return@collectLatest
                coroutineScope {
                    launch { observeLineup() }
                    presetsJob = launch { observePresets() }
                    launch { observeVisibility() }
                }
            }
        }
    }

    private suspend fun observeLineup() {
        repository.observeLineup().collect { result ->
            result.onSuccess { lineup ->
                activeLineup = lineup
                if (!state.isEditing && state.viewedPreset == null) displayLineup(lineup)
                updateState { copy(isLoading = false) }
            }.onFailure { error ->
                updateState { copy(isLoading = false, errorMessage = error.message) }
            }
        }
    }

    private suspend fun observePresets() {
        repository.observePresets().collect { result ->
            result.onSuccess { presets ->
                val viewedId = state.viewedPreset?.id
                updateState { copy(presets = presets, isLoadingPresets = false) }
                if (viewedId != null &&
                    !state.isEditing &&
                    !state.isSaving &&
                    state.nameDialog == null &&
                    state.pendingAction == null &&
                    state.editorPanel == null
                ) {
                    openPreset(presets.firstOrNull { it.id == viewedId })
                }
            }.onFailure { error ->
                updateState { copy(isLoadingPresets = false, libraryError = error.lineupFailure()) }
            }
        }
    }

    private suspend fun observeVisibility() {
        repository.observeVisibility().collect { result ->
            result.onSuccess { visible ->
                updateState { copy(isPublic = visible, visibilityError = null) }
            }.onFailure { error ->
                updateState { copy(visibilityError = error.message ?: "Freigabe konnte nicht geladen werden.") }
            }
        }
    }

    private fun displayLineup(lineup: SavedLineup?) {
        val assignments = lineup?.assignments.orEmpty()
        val ids = state.availablePlayers.map { it.id }.toSet()
        updateState {
            val formation = lineup?.formation ?: LineupFormation.F_4_2_3_1_WIDE
            copy(
                selectedFormation = formation,
                fieldPositions = if (rosterLoaded) assignments.filterValues { it.id in ids } else assignments,
                missingPlayerNames = if (rosterLoaded) assignments.values.filter { it.id !in ids }.map { it.name } else emptyList(),
                strikerFilter = LineupStrikerFilter.entries.first { it.count == formation.strikerCount },
                positionAwaitingAssignment = null,
            )
        }
    }

    private fun openPreset(preset: LineupPreset?) {
        updateState {
            copy(
                viewedPreset = preset,
                isEditing = false,
                isEditable = false,
                editorOriginal = null,
                pendingAction = null,
                libraryError = null,
                errorMessage = null,
                editorPanel = null,
            )
        }
        displayLineup(preset?.lineup ?: activeLineup)
    }

    private fun requestAction(action: LineupPendingAction) {
        updateState { copy(editorPanel = null) }
        if (state.hasUnsavedChanges) {
            updateState { copy(pendingAction = action) }
        } else {
            performNavigation(action)
        }
    }

    private fun performNavigation(action: LineupPendingAction) {
        when (action) {
            is LineupPendingAction.Open -> {
                val preset = action.presetId?.let { id -> state.presets.firstOrNull { it.id == id } }
                if (action.presetId != null && preset == null) {
                    updateState { copy(pendingAction = null, libraryError = LineupFailure.CONFLICT) }
                } else {
                    openPreset(preset)
                }
            }
            LineupPendingAction.CancelEditing -> {
                val latest = state.presets.firstOrNull { it.id == state.viewedPreset?.id }
                openPreset(latest)
            }
            else -> Unit
        }
    }

    private fun confirmAction() {
        when (val action = state.pendingAction) {
            LineupPendingAction.Activate -> {
                if (ensureHost() && state.viewedPreset != null) saveActiveLineup()
            }
            LineupPendingAction.Delete -> deletePreset()
            is LineupPendingAction.Open, LineupPendingAction.CancelEditing -> performNavigation(action)
            null -> Unit
        }
    }

    private fun startEditing() {
        if (!ensureHost() || state.isLoading || state.isEditing) return
        updateState {
            copy(
                isEditing = true,
                isEditable = true,
                editorOriginal = currentDraft(),
                strikerFilter = LineupStrikerFilter.entries.first { it.count == selectedFormation.strikerCount },
                libraryError = null,
                errorMessage = null,
                editorPanel = null,
            )
        }
    }

    private fun assignPlayer(player: LineupPlayer) {
        if (!ensureEditable()) return
        val target = state.positionAwaitingAssignment
        if (target == null) {
            updateState { copy(libraryError = LineupFailure.INVALID_DATA) }
            return
        }
        if (state.availablePlayers.none { it.id == player.id }) {
            updateState { copy(libraryError = LineupFailure.INVALID_DATA) }
            return
        }
        updateState {
            copy(
                fieldPositions = fieldPositions.filterValues { it.id != player.id } + (target to player),
                positionAwaitingAssignment = null,
            )
        }
    }

    private fun showNameDialog(dialog: LineupNameDialog) {
        if (!ensureHost()) return
        if (dialog == LineupNameDialog.RENAME && (state.viewedPreset == null || state.isEditing)) return
        if (dialog == LineupNameDialog.CREATE && !state.isEditing) return
        updateState {
            copy(
                nameDialog = dialog,
                presetName = if (dialog == LineupNameDialog.RENAME) viewedPreset?.name.orEmpty() else "",
                libraryError = null,
                editorPanel = null,
            )
        }
    }

    private fun saveNamedPreset() {
        if (!ensureHost() || state.nameDialog == null) return
        if (!state.canSubmitPresetName) {
            updateState { copy(libraryError = LineupFailure.INVALID_NAME) }
            return
        }
        val existing = if (state.nameDialog == LineupNameDialog.RENAME) state.viewedPreset else null
        val lineup = existing?.lineup ?: currentDraft()
        savePreset(state.presetName, lineup, existing)
    }

    private fun saveFormation() {
        if (!ensureEditable()) return
        updateState { copy(editorPanel = null) }
        val preset = state.viewedPreset
        if (preset == null) saveActiveLineup() else savePreset(preset.name, currentDraft(), preset)
    }

    private fun savePreset(
        name: String,
        lineup: SavedLineup,
        existing: LineupPreset?,
    ) {
        val club = LoginSessionStore.currentClubKey
        runOperation {
            repository.savePreset(club, name, lineup, existing).onSuccess { saved ->
                updateState {
                    copy(
                        presets = (presets.filterNot { it.id == saved.id } + saved).sortedBy { it.name.lowercase() },
                        nameDialog = null,
                    )
                }
                openPreset(saved)
            }.onFailure { showLibraryError(it) }
        }
    }

    private fun saveActiveLineup() {
        val club = LoginSessionStore.currentClubKey
        val revision = if (state.pendingAction == LineupPendingAction.Activate) activationRevision else state.editorOriginal?.revision ?: 0
        val lineup = currentDraft().copy(revision = revision)
        runOperation {
            repository.saveLineup(club, lineup).onSuccess { saved ->
                activeLineup = saved
                openPreset(null)
                AnalyticsManager.logEvent(FeatureAnalyticsEvent.LINEUP_SAVED)
            }.onFailure { showLibraryError(it) }
        }
    }

    private fun deletePreset() {
        if (!ensureHost()) return
        val preset = state.viewedPreset ?: return
        val club = LoginSessionStore.currentClubKey
        runOperation {
            repository.deletePreset(club, preset).onSuccess {
                updateState { copy(presets = presets.filterNot { it.id == preset.id }) }
                openPreset(null)
            }.onFailure { showLibraryError(it) }
        }
    }

    private fun runOperation(block: suspend () -> Unit) {
        val generation = sessionGeneration
        updateState { copy(isSaving = true, libraryError = null) }
        operation = viewModelScope.launch {
            try {
                block()
            } finally {
                if (sessionGeneration == generation) updateState { copy(isSaving = false) }
            }
        }
    }

    private fun showLibraryError(error: Throwable) {
        updateState { copy(libraryError = error.lineupFailure(), pendingAction = null) }
    }

    private fun currentDraft() = SavedLineup(state.selectedFormation, state.fieldPositions, activeLineup?.revision ?: 0)

    private fun setVisibility(isPublic: Boolean) {
        if (!ensureHost() || state.isUpdatingVisibility || state.isPublic == isPublic) return
        updateState { copy(isUpdatingVisibility = true, visibilityError = null) }
        visibilityOperation = viewModelScope.launch {
            repository.setVisibility(isPublic).onSuccess {
                AnalyticsManager.logEvent(FeatureAnalyticsEvent.LINEUP_VISIBILITY_CHANGED, mapOf(AnalyticsParamKey.ENABLED to isPublic))
                updateState { copy(isPublic = isPublic, isUpdatingVisibility = false) }
            }.onFailure { error ->
                updateState {
                    copy(isUpdatingVisibility = false, visibilityError = error.message ?: "Freigabe konnte nicht geändert werden.")
                }
            }
        }
    }

    private fun ensureHost(): Boolean {
        val isHost = LoginSessionStore.isCurrentUserHost && LoginSessionStore.currentSession == observedSession && state.isLibraryEnabled
        updateState {
            copy(
                isHost = isHost,
                isEditing = isEditing && isHost,
                isEditable = isEditable && isHost,
                libraryError = if (isHost) libraryError else LineupFailure.FORBIDDEN,
            )
        }
        return isHost
    }

    private fun ensureEditable(): Boolean = ensureHost() && state.isEditable
}

private fun Throwable.lineupFailure(): LineupFailure = generateSequence(this) { it.cause }
    .filterIsInstance<LineupException>().firstOrNull()?.failure ?: LineupFailure.UNAVAILABLE
