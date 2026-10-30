package com.example.ofcapp.presentation.lineup

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.domain.repository.LineupFailure
import com.example.ofcapp.domain.repository.LineupPreset
import com.example.ofcapp.domain.repository.SavedLineup

data class LineupViewState(
    val availablePlayers: List<LineupPlayer>,
    val selectedFormation: LineupFormation,
    val fieldPositions: Map<LineupPositionId, LineupPlayer>,
    val currentPlayerName: String = "",
    val positionAwaitingAssignment: LineupPositionId?,
    val isHost: Boolean,
    val isEditing: Boolean,
    val isEditable: Boolean,
    val isLoading: Boolean,
    val isSaving: Boolean,
    val errorMessage: String?,
    val isPublic: Boolean = false,
    val isUpdatingVisibility: Boolean = false,
    val visibilityError: String? = null,
    val strikerFilter: LineupStrikerFilter = LineupStrikerFilter.entries.first { it.count == selectedFormation.strikerCount },
    val isLibraryEnabled: Boolean = false,
    val presets: List<LineupPreset> = emptyList(),
    val isLoadingPresets: Boolean = false,
    val viewedPreset: LineupPreset? = null,
    val editorOriginal: SavedLineup? = null,
    val missingPlayerNames: List<String> = emptyList(),
    val libraryError: LineupFailure? = null,
    val pendingAction: LineupPendingAction? = null,
    val nameDialog: LineupNameDialog? = null,
    val presetName: String = "",
    val editorPanel: LineupEditorPanel? = null,
) : BaseViewState {
    private val normalizedCurrentPlayerKey = currentPlayerName.normalizedLineupPlayerKey()

    val formationPositions: List<LineupFieldPosition>
        get() = selectedFormation.fieldPositions

    val availableFormations: List<LineupFormation>
        get() = LineupFormation.entries.filter { it.strikerCount == strikerFilter.count }

    val selectedFormationIndex: Int
        get() = availableFormations.indexOf(selectedFormation).coerceAtLeast(0)

    val hasUnsavedChanges: Boolean
        get() = isEditing && editorOriginal?.let { it.formation != selectedFormation || it.assignments != fieldPositions } == true

    val lineupChoices: List<LineupChoice>
        get() = listOf(LineupChoice(null, "")) + presets.map { LineupChoice(it.id, "${it.name} (${it.lineup.formation.label})") }

    val selectedLineupChoice: LineupChoice
        get() = lineupChoices.firstOrNull { it.id == viewedPreset?.id } ?: LineupChoice(viewedPreset?.id, viewedPreset?.name.orEmpty())

    val canSubmitPresetName: Boolean
        get() = presetName.trim().length in 1..60 && !isSaving

    val isCurrentPlayerNominated: Boolean
        get() = fieldPositions.values.any { player -> isCurrentPlayer(player) }

    fun isCurrentPlayer(player: LineupPlayer?): Boolean {
        if (normalizedCurrentPlayerKey.isBlank() || player == null) return false

        return player.id.normalizedLineupPlayerKey() == normalizedCurrentPlayerKey ||
            player.name.normalizedLineupPlayerKey() == normalizedCurrentPlayerKey
    }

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
            errorMessage = null,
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
