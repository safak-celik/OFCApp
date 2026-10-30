package com.example.ofcapp.presentation.lineup

import com.example.ofcapp.base.BaseViewState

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
) : BaseViewState {
    private val normalizedCurrentPlayerKey = currentPlayerName.normalizedLineupPlayerKey()

    val formationPositions: List<LineupFieldPosition>
        get() = selectedFormation.fieldPositions

    val availableFormations: List<LineupFormation>
        get() = LineupFormation.entries.filter { it.strikerCount == strikerFilter.count }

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

private val lineupWhitespace = Regex("\\s+")

private fun String.normalizedLineupPlayerKey(): String = trim()
    .lowercase()
    .replace(lineupWhitespace, "")
