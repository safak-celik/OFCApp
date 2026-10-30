package com.example.ofcapp.presentation.lineup

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AnalyticsParamKey
import com.example.ofcapp.analytics.FeatureAnalyticsEvent
import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.data.repository.lineup.DomainLineupRepository
import com.example.ofcapp.data.repository.lineup.SavedLineup
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class LineupViewModel(private val repository: DomainLineupRepository, initialState: LineupViewState = LineupViewState.empty()) :
    BaseViewModel<LineupViewState, LineupEvent>(initialState = initialState) {
    private var observeJob: Job? = null
    private var editingSnapshot: SavedLineup? = null

    init {
        updateHostState()
        observeLineup()
        observeVisibility()
    }

    override fun onEvent(event: LineupEvent) {
        when (event) {
            is LineupEvent.ChangeStrikerFilter -> {
                if (!ensureEditable()) return
                updateState { copy(strikerFilter = event.filter) }
            }
            is LineupEvent.ChangeFormation -> changeFormation(event.formation)
            is LineupEvent.PositionClicked -> {
                if (!ensureEditable()) return
                updateState { copy(positionAwaitingAssignment = event.positionId, errorMessage = null) }
            }
            is LineupEvent.PlayerSelected -> assignPlayerToAwaitingPosition(event.player)
            is LineupEvent.RemovePlayerFromPosition -> removePlayerFromPosition(event.positionId)
            LineupEvent.StartEditing -> startEditing()
            LineupEvent.CancelEditing -> cancelEditing()
            LineupEvent.SaveFormation -> saveFormation()
            is LineupEvent.SetVisibility -> setVisibility(event.isPublic)
            LineupEvent.DismissPlayerSelection -> updateState { copy(positionAwaitingAssignment = null) }
        }
    }

    fun setAvailablePlayers(players: List<LineupPlayer>) {
        val normalizedPlayers = players.distinctBy { it.id }.sortedBy { it.name.lowercase() }
        val availablePlayerIds = normalizedPlayers.map { it.id }.toSet()
        updateState {
            copy(
                availablePlayers = normalizedPlayers,
                fieldPositions = fieldPositions.filterValues { assignedPlayer ->
                    assignedPlayer.id in availablePlayerIds
                },
                currentPlayerName = LoginSessionStore.currentPlayerName,
                isHost = LoginSessionStore.isCurrentUserHost,
                isEditable = LoginSessionStore.isCurrentUserHost && isEditing,
            )
        }
    }

    private fun changeFormation(formation: LineupFormation) {
        if (!ensureEditable()) return
        updateState {
            val allowedPositions = formation.fieldPositions.map { it.positionId }.toSet()
            copy(
                selectedFormation = formation,
                fieldPositions = fieldPositions.filterKeys { it in allowedPositions },
                positionAwaitingAssignment = null,
                errorMessage = null,
            )
        }
    }

    private fun saveFormation() {
        if (!ensureEditable()) return
        saveCurrentLineup()
    }

    private fun assignPlayerToAwaitingPosition(player: LineupPlayer) {
        if (!ensureEditable()) return
        val targetPosition = state.positionAwaitingAssignment
        if (targetPosition == null) {
            updateState { copy(errorMessage = "Bitte wähle zuerst eine Position aus.") }
            return
        }

        updateState {
            copy(
                fieldPositions = fieldPositions
                    .filterValues { it.id != player.id }
                    .plus(targetPosition to player),
                positionAwaitingAssignment = null,
                errorMessage = null,
            )
        }
    }

    private fun removePlayerFromPosition(positionId: LineupPositionId) {
        if (!ensureEditable()) return
        updateState {
            copy(
                fieldPositions = fieldPositions - positionId,
                positionAwaitingAssignment = null,
                errorMessage = null,
            )
        }
    }

    private fun updateHostState() {
        val isHost = LoginSessionStore.isCurrentUserHost
        updateState {
            copy(
                isHost = isHost,
                currentPlayerName = LoginSessionStore.currentPlayerName,
                isEditing = isEditing && isHost,
                isEditable = isHost && isEditing,
            )
        }
    }

    private fun observeLineup() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            repository.observeLineup().collect { result ->
                result
                    .onSuccess { savedLineup ->
                        updateState {
                            val isHost = LoginSessionStore.isCurrentUserHost
                            if (isEditing && isHost) {
                                return@updateState copy(
                                    isHost = true,
                                    currentPlayerName = LoginSessionStore.currentPlayerName,
                                    isEditable = true,
                                    isLoading = false,
                                    errorMessage = null,
                                )
                            }

                            copy(
                                selectedFormation = savedLineup?.formation ?: selectedFormation,
                                fieldPositions = savedLineup?.assignments.orEmpty(),
                                currentPlayerName = LoginSessionStore.currentPlayerName,
                                positionAwaitingAssignment = null,
                                isHost = isHost,
                                isEditing = false,
                                isEditable = false,
                                isLoading = false,
                                errorMessage = null,
                            )
                        }
                    }
                    .onFailure { throwable ->
                        updateState {
                            val isHost = LoginSessionStore.isCurrentUserHost
                            copy(
                                isHost = isHost,
                                currentPlayerName = LoginSessionStore.currentPlayerName,
                                isEditable = isHost && isEditing,
                                isLoading = false,
                                errorMessage = throwable.message,
                            )
                        }
                    }
            }
        }
    }

    private fun observeVisibility() {
        viewModelScope.launch {
            repository.observeVisibility().collect { result ->
                result.onSuccess { isPublic ->
                    updateState { copy(isPublic = isPublic, visibilityError = null) }
                }.onFailure { error ->
                    updateState { copy(visibilityError = error.message ?: "Freigabe konnte nicht geladen werden.") }
                }
            }
        }
    }

    private fun setVisibility(isPublic: Boolean) {
        updateHostState()
        if (!state.isHost || state.isUpdatingVisibility || state.isPublic == isPublic) {
            if (!state.isHost) showHostOnlyError()
            return
        }
        updateState { copy(isUpdatingVisibility = true, visibilityError = null) }
        viewModelScope.launch {
            repository.setVisibility(isPublic)
                .onSuccess {
                    AnalyticsManager.logEvent(FeatureAnalyticsEvent.LINEUP_VISIBILITY_CHANGED, mapOf(AnalyticsParamKey.ENABLED to isPublic))
                    updateState { copy(isPublic = isPublic, isUpdatingVisibility = false, visibilityError = null) }
                }
                .onFailure { error ->
                    updateState {
                        copy(
                            isUpdatingVisibility = false,
                            visibilityError = error.message ?: "Freigabe konnte nicht geändert werden.",
                        )
                    }
                }
        }
    }

    private fun saveCurrentLineup() {
        val isHost = LoginSessionStore.isCurrentUserHost
        val lineup = SavedLineup(
            formation = state.selectedFormation,
            assignments = state.fieldPositions,
        )
        viewModelScope.launch {
            updateState {
                copy(
                    isHost = isHost,
                    currentPlayerName = LoginSessionStore.currentPlayerName,
                    isSaving = true,
                    isEditing = false,
                    isEditable = false,
                    positionAwaitingAssignment = null,
                    errorMessage = null,
                )
            }
            repository.saveLineup(lineup)
                .onSuccess {
                    AnalyticsManager.logEvent(FeatureAnalyticsEvent.LINEUP_SAVED)
                    editingSnapshot = null
                    updateState {
                        copy(
                            isSaving = false,
                            currentPlayerName = LoginSessionStore.currentPlayerName,
                            isEditing = false,
                            isEditable = false,
                            positionAwaitingAssignment = null,
                        )
                    }
                }
                .onFailure { throwable ->
                    val hostStillActive = LoginSessionStore.isCurrentUserHost
                    updateState {
                        copy(
                            isHost = hostStillActive,
                            currentPlayerName = LoginSessionStore.currentPlayerName,
                            isSaving = false,
                            isEditing = hostStillActive,
                            isEditable = hostStillActive,
                            errorMessage = throwable.message,
                        )
                    }
                }
        }
    }

    private fun startEditing() {
        updateHostState()
        if (!state.isHost) {
            showHostOnlyError()
            return
        }
        editingSnapshot = SavedLineup(
            formation = state.selectedFormation,
            assignments = state.fieldPositions,
        )
        updateState {
            copy(
                isEditing = true,
                isEditable = true,
                strikerFilter = LineupStrikerFilter.entries.first { it.count == selectedFormation.strikerCount },
                errorMessage = null,
            )
        }
    }

    private fun cancelEditing() {
        updateHostState()
        if (!state.isHost) {
            showHostOnlyError()
            return
        }
        val snapshot = editingSnapshot
        editingSnapshot = null
        updateState {
            copy(
                selectedFormation = snapshot?.formation ?: selectedFormation,
                fieldPositions = snapshot?.assignments ?: fieldPositions,
                positionAwaitingAssignment = null,
                isEditing = false,
                isEditable = false,
                errorMessage = null,
            )
        }
    }

    private fun ensureEditable(): Boolean {
        updateHostState()
        if (state.isEditable) return true

        showHostOnlyError()
        return false
    }

    private fun showHostOnlyError() {
        val message = "Nur der Host kann die Taktiktafel bearbeiten."
        updateState {
            copy(
                positionAwaitingAssignment = null,
                errorMessage = message,
            )
        }
    }
}
