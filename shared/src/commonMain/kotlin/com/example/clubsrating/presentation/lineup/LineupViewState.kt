package com.example.clubsrating.presentation.lineup

import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.domain.repository.LineupFailure
import com.example.clubsrating.domain.repository.LineupPreset
import com.example.clubsrating.domain.repository.SavedLineup

data class LineupViewState(
    val availablePlayers: List<LineupPlayer>,
    val isRosterLoaded: Boolean = false,
    val selectedFormation: LineupFormation,
    val fieldPositions: Map<LineupPositionId, LineupPlayer>,
    val currentPlayerName: String = "",
    val positionAwaitingAssignment: LineupPositionId?,
    val isHost: Boolean,
    val isEditing: Boolean,
    val isEditable: Boolean,
    val isLoading: Boolean,
    val isSaving: Boolean,
    val loadError: AppError? = null,
    val isPublic: Boolean = false,
    val isUpdatingVisibility: Boolean = false,
    val visibilityFailure: ActionFailure? = null,
    val isLibraryEnabled: Boolean = false,
    val presets: List<LineupPreset> = emptyList(),
    val isLoadingPresets: Boolean = false,
    val viewedPreset: LineupPreset? = null,
    val editorOriginal: SavedLineup? = null,
    val libraryError: LineupFailure? = null,
    val pendingAction: LineupPendingAction? = null,
    val nameDialog: LineupNameDialog? = null,
    val presetName: String = "",
    val editorPanel: LineupEditorPanel? = null,
    val shareRequestId: Int = 0,
    val isSharingLineup: Boolean = false,
) : BaseViewState {
    private val normalizedCurrentPlayerKey = currentPlayerName.normalizedLineupPlayerKey()

    /**
     * Assigned players the roster does not list. They stay in the lineup: the roster comes from EA and can be
     * incomplete at any time, so only the host takes a player out.
     */
    val missingPlayerNames: List<String>
        get() {
            if (!isRosterLoaded) return emptyList()
            val ids = availablePlayers.map { it.id }.toSet()
            return fieldPositions.values.filter { it.id !in ids }.map { it.name }.distinct()
        }

    val formationPositions: List<LineupFieldPosition>
        get() = selectedFormation.fieldPositions

    /** How many positions of the selected formation have a player. */
    val filledPositionCount: Int
        get() = formationPositions.count { it.positionId in fieldPositions }

    /**
     * The free position to fill after [position]: the next one in formation order, continuing at the start. Null when
     * the lineup is full or there is nobody left to put on it.
     */
    fun nextFreePositionAfter(position: LineupPositionId): LineupPositionId? {
        val assignedIds = fieldPositions.values.map { it.id }.toSet()
        if (availablePlayers.all { it.id in assignedIds }) return null
        val order = formationPositions.map { it.positionId }
        val start = order.indexOf(position) + 1
        return (order.drop(start) + order.take(start)).firstOrNull { it !in fieldPositions }
    }

    val hasUnsavedChanges: Boolean
        get() = isEditing && editorOriginal?.let { it.formation != selectedFormation || it.assignments != fieldPositions } == true

    val lineupChoices: List<LineupChoice>
        get() = listOf(LineupChoice(null, "")) + presets.map { LineupChoice(it.id, "${it.name} (${it.lineup.formation.label})") }

    val canSubmitPresetName: Boolean
        get() = presetName.trim().length in 1..60 && !isSaving

    fun isCurrentPlayer(player: LineupPlayer?): Boolean = !(normalizedCurrentPlayerKey.isBlank() || player == null) &&
        (
            player.id.normalizedLineupPlayerKey() == normalizedCurrentPlayerKey ||
                player.name.normalizedLineupPlayerKey() == normalizedCurrentPlayerKey
            )

    companion object {
        fun empty(): LineupViewState = LineupViewState(
            availablePlayers = emptyList(),
            selectedFormation = LineupFormation.F_4_2_3_1_WIDE,
            fieldPositions = emptyMap(),
            currentPlayerName = "",
            positionAwaitingAssignment = null,
            isHost = false,
            isEditing = false,
            isEditable = false,
            isLoading = true,
            isSaving = false,
        )
    }
}

data class LineupChoice(val id: String?, val label: String)

enum class LineupNameDialog { CREATE, RENAME }

enum class LineupEditorPanel { PRESETS, SAVE, OPTIONS }

sealed interface LineupPendingAction {
    data class Open(val presetId: String?) : LineupPendingAction
    data object CancelEditing : LineupPendingAction
    data object Activate : LineupPendingAction
    data object Delete : LineupPendingAction
}

private val lineupWhitespace = Regex("\\s+")

private fun String.normalizedLineupPlayerKey(): String = trim()
    .lowercase()
    .replace(lineupWhitespace, "")
