package com.example.ofcapp.presentation.lineup

import com.example.ofcapp.base.BaseEvent
import com.example.ofcapp.base.BaseViewState

data class LineupPlayer(val id: String, val name: String, val position: String)

enum class LineupFormation(val label: String) {
    F_4_2_3_1("4-2-3-1"),
    F_4_5_1("4-5-1"),
    F_4_3_3_WIDE_AM("4-3-3 (1) "),
    F_4_3_3("4-3-3 (2)"),
    F_4_3_3_WIDE_DM("4-3-3 (3)"),
    F_4_2_2_2("4-2-2-2"),
    F_3_5_2("3-5-2"),
    F_3_4_1_2("3-4-1-2"),
}

enum class LineupPositionId(val label: String) {
    GK("TW"),
    LB("LV"),
    LCB("IV"),
    CB("IV"),
    RCB("IV"),
    RB("RV"),
    LDM("LDM"),
    RDM("RDM"),
    CDM("ZDM"),
    LCM("ZM"),
    CM("ZM"),
    RCM("ZM"),
    LW("LF"),
    LM("LM"),
    LOM("LOM"),
    LAM("ZOM"),
    CAM("ZOM"),
    RAM("ZOM"),
    ROM("ROM"),
    RM("RM"),
    RW("RF"),
    LST("ST"),
    RST("ST"),
    ST("ST"),
}

data class LineupFieldPosition(val positionId: LineupPositionId, val x: Float, val y: Float)

data class LineupState(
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
) : BaseViewState {
    private val normalizedCurrentPlayerKey = currentPlayerName.normalizedLineupPlayerKey()

    val formationPositions: List<LineupFieldPosition>
        get() = selectedFormation.fieldPositions

    val isCurrentPlayerNominated: Boolean
        get() = fieldPositions.values.any { player -> isCurrentPlayer(player) }

    fun isCurrentPlayer(player: LineupPlayer?): Boolean {
        if (normalizedCurrentPlayerKey.isBlank() || player == null) return false

        return player.id.normalizedLineupPlayerKey() == normalizedCurrentPlayerKey ||
            player.name.normalizedLineupPlayerKey() == normalizedCurrentPlayerKey
    }

    companion object {
        fun empty(): LineupState = LineupState(
            availablePlayers = emptyList(),
            selectedFormation = LineupFormation.F_4_2_3_1,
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

sealed interface LineupIntent : BaseEvent {
    data class ChangeFormation(val formation: LineupFormation) : LineupIntent
    data class PositionClicked(val positionId: LineupPositionId) : LineupIntent
    data class PlayerSelected(val player: LineupPlayer) : LineupIntent
    data class RemovePlayerFromPosition(val positionId: LineupPositionId) : LineupIntent
    data object StartEditing : LineupIntent
    data object CancelEditing : LineupIntent
    data object SaveFormation : LineupIntent
    data class SetVisibility(val isPublic: Boolean) : LineupIntent
    data object DismissPlayerSelection : LineupIntent
}

val LineupFormation.fieldPositions: List<LineupFieldPosition>
    get() =
        when (this) {
            LineupFormation.F_4_2_3_1 -> listOf(
                LineupFieldPosition(LineupPositionId.GK, x = 0.50f, y = 0.92f),
                LineupFieldPosition(LineupPositionId.LB, x = 0.16f, y = 0.74f),
                LineupFieldPosition(LineupPositionId.LCB, x = 0.38f, y = 0.76f),
                LineupFieldPosition(LineupPositionId.RCB, x = 0.62f, y = 0.76f),
                LineupFieldPosition(LineupPositionId.RB, x = 0.84f, y = 0.74f),
                LineupFieldPosition(LineupPositionId.LDM, x = 0.38f, y = 0.58f),
                LineupFieldPosition(LineupPositionId.RDM, x = 0.62f, y = 0.58f),
                LineupFieldPosition(LineupPositionId.LM, x = 0.20f, y = 0.38f),
                LineupFieldPosition(LineupPositionId.CM, x = 0.50f, y = 0.38f),
                LineupFieldPosition(LineupPositionId.RM, x = 0.80f, y = 0.38f),
                LineupFieldPosition(LineupPositionId.ST, x = 0.50f, y = 0.16f),
            )

            LineupFormation.F_4_3_3 -> listOf(
                LineupFieldPosition(LineupPositionId.GK, x = 0.50f, y = 0.92f),
                LineupFieldPosition(LineupPositionId.LB, x = 0.16f, y = 0.74f),
                LineupFieldPosition(LineupPositionId.LCB, x = 0.38f, y = 0.76f),
                LineupFieldPosition(LineupPositionId.RCB, x = 0.62f, y = 0.76f),
                LineupFieldPosition(LineupPositionId.RB, x = 0.84f, y = 0.74f),
                LineupFieldPosition(LineupPositionId.LCM, x = 0.30f, y = 0.54f),
                LineupFieldPosition(LineupPositionId.CM, x = 0.50f, y = 0.50f),
                LineupFieldPosition(LineupPositionId.RCM, x = 0.70f, y = 0.54f),
                LineupFieldPosition(LineupPositionId.LW, x = 0.20f, y = 0.22f),
                LineupFieldPosition(LineupPositionId.ST, x = 0.50f, y = 0.16f),
                LineupFieldPosition(LineupPositionId.RW, x = 0.80f, y = 0.22f),
            )

            LineupFormation.F_4_3_3_WIDE_AM -> listOf(
                LineupFieldPosition(LineupPositionId.GK, x = 0.50f, y = 0.92f),
                LineupFieldPosition(LineupPositionId.LB, x = 0.16f, y = 0.74f),
                LineupFieldPosition(LineupPositionId.LCB, x = 0.38f, y = 0.76f),
                LineupFieldPosition(LineupPositionId.RCB, x = 0.62f, y = 0.76f),
                LineupFieldPosition(LineupPositionId.RB, x = 0.84f, y = 0.74f),
                LineupFieldPosition(LineupPositionId.LM, x = 0.24f, y = 0.52f),
                LineupFieldPosition(LineupPositionId.CAM, x = 0.50f, y = 0.40f),
                LineupFieldPosition(LineupPositionId.RM, x = 0.76f, y = 0.52f),
                LineupFieldPosition(LineupPositionId.LW, x = 0.20f, y = 0.22f),
                LineupFieldPosition(LineupPositionId.ST, x = 0.50f, y = 0.16f),
                LineupFieldPosition(LineupPositionId.RW, x = 0.80f, y = 0.22f),
            )

            LineupFormation.F_4_3_3_WIDE_DM -> listOf(
                LineupFieldPosition(LineupPositionId.GK, x = 0.50f, y = 0.92f),
                LineupFieldPosition(LineupPositionId.LB, x = 0.16f, y = 0.74f),
                LineupFieldPosition(LineupPositionId.LCB, x = 0.38f, y = 0.76f),
                LineupFieldPosition(LineupPositionId.RCB, x = 0.62f, y = 0.76f),
                LineupFieldPosition(LineupPositionId.RB, x = 0.84f, y = 0.74f),
                LineupFieldPosition(LineupPositionId.LM, x = 0.24f, y = 0.52f),
                LineupFieldPosition(LineupPositionId.CDM, x = 0.50f, y = 0.58f),
                LineupFieldPosition(LineupPositionId.RM, x = 0.76f, y = 0.52f),
                LineupFieldPosition(LineupPositionId.LW, x = 0.20f, y = 0.22f),
                LineupFieldPosition(LineupPositionId.ST, x = 0.50f, y = 0.16f),
                LineupFieldPosition(LineupPositionId.RW, x = 0.80f, y = 0.22f),
            )

            LineupFormation.F_4_2_2_2 -> listOf(
                LineupFieldPosition(LineupPositionId.GK, x = 0.50f, y = 0.92f),
                LineupFieldPosition(LineupPositionId.LB, x = 0.16f, y = 0.74f),
                LineupFieldPosition(LineupPositionId.LCB, x = 0.38f, y = 0.76f),
                LineupFieldPosition(LineupPositionId.RCB, x = 0.62f, y = 0.76f),
                LineupFieldPosition(LineupPositionId.RB, x = 0.84f, y = 0.74f),
                LineupFieldPosition(LineupPositionId.LDM, x = 0.38f, y = 0.58f),
                LineupFieldPosition(LineupPositionId.RDM, x = 0.62f, y = 0.58f),
                LineupFieldPosition(LineupPositionId.LOM, x = 0.20f, y = 0.38f),
                LineupFieldPosition(LineupPositionId.ROM, x = 0.80f, y = 0.38f),
                LineupFieldPosition(LineupPositionId.LST, x = 0.38f, y = 0.16f),
                LineupFieldPosition(LineupPositionId.RST, x = 0.62f, y = 0.16f),
            )

            LineupFormation.F_4_5_1 -> listOf(
                LineupFieldPosition(LineupPositionId.GK, x = 0.50f, y = 0.92f),
                LineupFieldPosition(LineupPositionId.LB, x = 0.16f, y = 0.74f),
                LineupFieldPosition(LineupPositionId.LCB, x = 0.38f, y = 0.76f),
                LineupFieldPosition(LineupPositionId.RCB, x = 0.62f, y = 0.76f),
                LineupFieldPosition(LineupPositionId.RB, x = 0.84f, y = 0.74f),
                LineupFieldPosition(LineupPositionId.LM, x = 0.14f, y = 0.46f),
                LineupFieldPosition(LineupPositionId.LCM, x = 0.36f, y = 0.52f),
                LineupFieldPosition(LineupPositionId.CAM, x = 0.50f, y = 0.34f),
                LineupFieldPosition(LineupPositionId.RCM, x = 0.64f, y = 0.52f),
                LineupFieldPosition(LineupPositionId.RM, x = 0.86f, y = 0.46f),
                LineupFieldPosition(LineupPositionId.ST, x = 0.50f, y = 0.16f),
            )

            LineupFormation.F_3_5_2 -> listOf(
                LineupFieldPosition(LineupPositionId.GK, x = 0.50f, y = 0.92f),
                LineupFieldPosition(LineupPositionId.LCB, x = 0.28f, y = 0.80f),
                LineupFieldPosition(LineupPositionId.CB, x = 0.50f, y = 0.76f),
                LineupFieldPosition(LineupPositionId.RCB, x = 0.72f, y = 0.80f),
                LineupFieldPosition(LineupPositionId.LM, x = 0.12f, y = 0.48f),
                LineupFieldPosition(LineupPositionId.LDM, x = 0.36f, y = 0.56f),
                LineupFieldPosition(LineupPositionId.CAM, x = 0.50f, y = 0.35f),
                LineupFieldPosition(LineupPositionId.RDM, x = 0.64f, y = 0.56f),
                LineupFieldPosition(LineupPositionId.RM, x = 0.88f, y = 0.48f),
                LineupFieldPosition(LineupPositionId.LST, x = 0.38f, y = 0.16f),
                LineupFieldPosition(LineupPositionId.RST, x = 0.62f, y = 0.16f),
            )

            LineupFormation.F_3_4_1_2 -> listOf(
                LineupFieldPosition(LineupPositionId.GK, x = 0.50f, y = 0.92f),
                LineupFieldPosition(LineupPositionId.LCB, x = 0.28f, y = 0.80f),
                LineupFieldPosition(LineupPositionId.CB, x = 0.50f, y = 0.76f),
                LineupFieldPosition(LineupPositionId.RCB, x = 0.72f, y = 0.80f),
                LineupFieldPosition(LineupPositionId.LM, x = 0.16f, y = 0.52f),
                LineupFieldPosition(LineupPositionId.LCM, x = 0.40f, y = 0.54f),
                LineupFieldPosition(LineupPositionId.RCM, x = 0.60f, y = 0.54f),
                LineupFieldPosition(LineupPositionId.RM, x = 0.84f, y = 0.52f),
                LineupFieldPosition(LineupPositionId.CAM, x = 0.50f, y = 0.34f),
                LineupFieldPosition(LineupPositionId.LST, x = 0.38f, y = 0.16f),
                LineupFieldPosition(LineupPositionId.RST, x = 0.62f, y = 0.16f),
            )
        }
