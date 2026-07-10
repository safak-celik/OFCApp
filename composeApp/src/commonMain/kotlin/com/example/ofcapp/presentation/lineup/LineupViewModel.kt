package com.example.ofcapp.presentation.lineup

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.viewModelScope
import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.data.repository.lineup.DomainLineupRepository
import com.example.ofcapp.data.repository.lineup.SavedLineup
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class LineupViewModel(private val repository: DomainLineupRepository, initialState: LineupState = LineupState.empty()) :
    BaseViewModel<LineupState, LineupIntent>(initialState = initialState) {
    private val _effect = mutableStateOf<LineupEffect?>(null)
    val effect: LineupEffect? get() = _effect.value
    private var observeJob: Job? = null

    init {
        updateHostState()
        observeLineup()
    }

    override fun onEvent(event: LineupIntent) {
        when (event) {
            is LineupIntent.ChangeFormation -> changeFormation(event.formation)
            is LineupIntent.PositionClicked -> {
                if (!ensureEditable()) return
                updateState { copy(positionAwaitingAssignment = event.positionId, errorMessage = null) }
            }
            is LineupIntent.PlayerSelected -> assignPlayerToAwaitingPosition(event.player)
            is LineupIntent.RemovePlayerFromPosition -> removePlayerFromPosition(event.positionId)
            LineupIntent.DismissPlayerSelection -> updateState { copy(positionAwaitingAssignment = null) }
        }
    }

    fun setAvailablePlayers(players: List<LineupPlayer>) {
        val normalizedPlayers = players.distinctBy { it.id }.sortedBy { it.name.lowercase() }
        updateState {
            copy(
                availablePlayers = normalizedPlayers,
                fieldPositions = fieldPositions.filterValues { assignedPlayer ->
                    normalizedPlayers.any { it.id == assignedPlayer.id }
                },
                isEditable = LoginSessionStore.isCurrentUserHost,
            )
        }
    }

    fun consumeEffect() {
        _effect.value = null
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
        saveCurrentLineup()
    }

    private fun assignPlayerToAwaitingPosition(player: LineupPlayer) {
        if (!ensureEditable()) return
        val targetPosition = state.positionAwaitingAssignment
        if (targetPosition == null) {
            _effect.value = LineupEffect.ShowError("Bitte wähle zuerst eine Position aus.")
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
        saveCurrentLineup()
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
        saveCurrentLineup()
    }

    private fun updateHostState() {
        updateState { copy(isEditable = LoginSessionStore.isCurrentUserHost) }
    }

    private fun observeLineup() {
        observeJob?.cancel()
        observeJob = viewModelScope.launch {
            repository.observeLineup().collect { result ->
                result
                    .onSuccess { savedLineup ->
                        updateState {
                            copy(
                                selectedFormation = savedLineup?.formation ?: selectedFormation,
                                fieldPositions = savedLineup?.assignments.orEmpty(),
                                positionAwaitingAssignment = null,
                                isEditable = LoginSessionStore.isCurrentUserHost,
                                isLoading = false,
                                errorMessage = null,
                            )
                        }
                    }
                    .onFailure { throwable ->
                        updateState {
                            copy(
                                isEditable = LoginSessionStore.isCurrentUserHost,
                                isLoading = false,
                                errorMessage = throwable.message,
                            )
                        }
                        _effect.value = LineupEffect.ShowError(throwable.message ?: "Taktiktafel konnte nicht geladen werden.")
                    }
            }
        }
    }

    private fun saveCurrentLineup() {
        val lineup = SavedLineup(
            formation = state.selectedFormation,
            assignments = state.fieldPositions,
        )
        viewModelScope.launch {
            updateState { copy(isSaving = true, errorMessage = null) }
            repository.saveLineup(lineup)
                .onSuccess {
                    updateState { copy(isSaving = false) }
                    _effect.value = LineupEffect.LineupSavedSuccessfully
                }
                .onFailure { throwable ->
                    updateState { copy(isSaving = false, errorMessage = throwable.message) }
                    _effect.value = LineupEffect.ShowError(throwable.message ?: "Taktiktafel konnte nicht gespeichert werden.")
                }
        }
    }

    private fun ensureEditable(): Boolean {
        updateHostState()
        if (state.isEditable) return true

        val message = "Nur der Host kann die Taktiktafel bearbeiten."
        updateState {
            copy(
                positionAwaitingAssignment = null,
                errorMessage = message,
            )
        }
        _effect.value = LineupEffect.ShowError(message)
        return false
    }
}
