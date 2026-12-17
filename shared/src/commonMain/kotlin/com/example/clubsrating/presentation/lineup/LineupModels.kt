package com.example.clubsrating.presentation.lineup

data class LineupPlayer(val id: String, val name: String, val position: String)

enum class LineupFormation(val label: String) {
    F_4_2_1_3("4-2-1-3"),
    F_4_3_1_2("4-3-1-2"),
    F_4_4_1_1("4-4-1-1"),
    F_4_1_2_1_2_NARROW("4-1-2-1-2 Narrow"),
    F_4_3_3_HOLDING("4-3-3 Holding"),
    F_4_3_3_WIDE_AM("4-3-3 Attack"),
    F_4_2_3_1_WIDE("4-2-3-1 Wide"),
    F_4_4_2_MID("4-4-2"),
    F_4_1_2_1_2_WIDE("4-1-2-1-2 Wide"),
    F_4_2_3_1("4-2-3-1"),
    F_4_3_2_1("4-3-2-1"),
    F_4_1_4_1("4-1-4-1"),
    F_4_3_3_WIDE_DM("4-3-3 Defend"),
    F_4_2_2_2("4-2-2-2"),
    F_4_3_3("4-3-3"),
    F_4_4_2_HOLDING("4-4-2 Holding"),
    F_4_2_4("4-2-4"),
    F_4_1_3_2("4-1-3-2"),
    F_4_5_1("4-5-1 Attack"),
    F_3_5_2("3-5-2"),
    F_4_5_1_FLAT("4-5-1 Flat"),
    F_5_2_1_2("5-2-1-2"),
    F_3_4_1_2("3-4-1-2"),
    F_5_3_2("5-3-2"),
    F_3_4_2_1("3-4-2-1"),
    F_5_2_3("5-2-3"),
    F_5_4_1("5-4-1"),
    F_3_4_3("3-4-3"),
    F_3_1_4_2("3-1-4-2"),
    F_4_4_2("4-4-2 (1)"),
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

val LineupFormation.strikerCount: Int
    get() = fieldPositions.count {
        it.positionId == LineupPositionId.ST ||
            it.positionId == LineupPositionId.LST ||
            it.positionId == LineupPositionId.RST ||
            it.positionId == LineupPositionId.LW ||
            it.positionId == LineupPositionId.RW
    }

/** All formations grouped by their number of forwards (wingers included), fewest first. */
val formationsByStrikerCount: Map<Int, List<LineupFormation>> =
    LineupFormation.entries.sortedBy { it.strikerCount }.groupBy { it.strikerCount }

val LineupFormation.fieldPositions: List<LineupFieldPosition>
    get() =
        when (this) {
            LineupFormation.F_4_2_3_1_WIDE -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.LDM, 0.38f, 0.58f),
                position(LineupPositionId.RDM, 0.62f, 0.58f),
                position(LineupPositionId.LM, 0.20f, 0.38f),
                position(LineupPositionId.CM, 0.50f, 0.38f),
                position(LineupPositionId.RM, 0.80f, 0.38f),
                position(LineupPositionId.ST, 0.50f, 0.16f),
            )

            LineupFormation.F_4_3_3 -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.LCM, 0.27f, 0.54f),
                position(LineupPositionId.CM, 0.50f, 0.50f),
                position(LineupPositionId.RCM, 0.73f, 0.54f),
                position(LineupPositionId.LW, 0.20f, 0.22f),
                position(LineupPositionId.ST, 0.50f, 0.16f),
                position(LineupPositionId.RW, 0.80f, 0.22f),
            )

            LineupFormation.F_4_3_3_WIDE_AM -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.LM, 0.24f, 0.52f),
                position(LineupPositionId.CAM, 0.50f, 0.40f),
                position(LineupPositionId.RM, 0.76f, 0.52f),
                position(LineupPositionId.LW, 0.20f, 0.22f),
                position(LineupPositionId.ST, 0.50f, 0.16f),
                position(LineupPositionId.RW, 0.80f, 0.22f),
            )

            LineupFormation.F_4_3_3_WIDE_DM -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.LM, 0.24f, 0.52f),
                position(LineupPositionId.CDM, 0.50f, 0.58f),
                position(LineupPositionId.RM, 0.76f, 0.52f),
                position(LineupPositionId.LW, 0.20f, 0.22f),
                position(LineupPositionId.ST, 0.50f, 0.16f),
                position(LineupPositionId.RW, 0.80f, 0.22f),
            )

            LineupFormation.F_4_2_2_2 -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.LDM, 0.38f, 0.58f),
                position(LineupPositionId.RDM, 0.62f, 0.58f),
                position(LineupPositionId.LOM, 0.20f, 0.38f),
                position(LineupPositionId.ROM, 0.80f, 0.38f),
                position(LineupPositionId.LST, 0.38f, 0.16f),
                position(LineupPositionId.RST, 0.62f, 0.16f),
            )

            LineupFormation.F_4_4_2 -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.LM, 0.20f, 0.48f),
                position(LineupPositionId.CAM, 0.50f, 0.35f),
                position(LineupPositionId.CDM, 0.50f, 0.58f),
                position(LineupPositionId.RM, 0.80f, 0.48f),
                position(LineupPositionId.LST, 0.38f, 0.16f),
                position(LineupPositionId.RST, 0.62f, 0.16f),
            )

            LineupFormation.F_4_4_2_MID -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.LM, 0.15f, 0.45f),
                position(LineupPositionId.LCM, 0.38f, 0.52f),
                position(LineupPositionId.RCM, 0.62f, 0.52f),
                position(LineupPositionId.RM, 0.85f, 0.45f),
                position(LineupPositionId.LST, 0.38f, 0.16f),
                position(LineupPositionId.RST, 0.62f, 0.16f),
            )

            LineupFormation.F_4_5_1 -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.LM, 0.14f, 0.46f),
                position(LineupPositionId.LCM, 0.36f, 0.52f),
                position(LineupPositionId.CAM, 0.50f, 0.34f),
                position(LineupPositionId.RCM, 0.64f, 0.52f),
                position(LineupPositionId.RM, 0.86f, 0.46f),
                position(LineupPositionId.ST, 0.50f, 0.16f),
            )

            LineupFormation.F_3_5_2 -> goalkeeper() + backThree() + listOf(
                position(LineupPositionId.LM, 0.12f, 0.48f),
                position(LineupPositionId.LDM, 0.36f, 0.56f),
                position(LineupPositionId.CAM, 0.50f, 0.35f),
                position(LineupPositionId.RDM, 0.64f, 0.56f),
                position(LineupPositionId.RM, 0.88f, 0.48f),
                position(LineupPositionId.LST, 0.38f, 0.16f),
                position(LineupPositionId.RST, 0.62f, 0.16f),
            )

            LineupFormation.F_3_4_1_2 -> goalkeeper() + backThree() + listOf(
                position(LineupPositionId.LM, 0.16f, 0.52f),
                position(LineupPositionId.LCM, 0.38f, 0.54f),
                position(LineupPositionId.RCM, 0.62f, 0.54f),
                position(LineupPositionId.RM, 0.84f, 0.52f),
                position(LineupPositionId.CAM, 0.50f, 0.34f),
                position(LineupPositionId.LST, 0.38f, 0.16f),
                position(LineupPositionId.RST, 0.62f, 0.16f),
            )

            LineupFormation.F_4_2_1_3 -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.LDM, 0.38f, 0.58f),
                position(LineupPositionId.RDM, 0.62f, 0.58f),
                position(LineupPositionId.CAM, 0.50f, 0.38f),
                position(LineupPositionId.LW, 0.20f, 0.20f),
                position(LineupPositionId.ST, 0.50f, 0.15f),
                position(LineupPositionId.RW, 0.80f, 0.20f),
            )

            LineupFormation.F_4_3_1_2 -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.LCM, 0.25f, 0.54f),
                position(LineupPositionId.CM, 0.50f, 0.52f),
                position(LineupPositionId.RCM, 0.75f, 0.54f),
                position(LineupPositionId.CAM, 0.50f, 0.34f),
                position(LineupPositionId.LST, 0.38f, 0.16f),
                position(LineupPositionId.RST, 0.62f, 0.16f),
            )

            LineupFormation.F_4_4_1_1 -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.LM, 0.14f, 0.48f),
                position(LineupPositionId.LCM, 0.38f, 0.52f),
                position(LineupPositionId.RCM, 0.62f, 0.52f),
                position(LineupPositionId.RM, 0.86f, 0.48f),
                position(LineupPositionId.CAM, 0.50f, 0.31f),
                position(LineupPositionId.ST, 0.50f, 0.15f),
            )

            LineupFormation.F_4_1_2_1_2_NARROW -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.CDM, 0.50f, 0.61f),
                position(LineupPositionId.LCM, 0.34f, 0.47f),
                position(LineupPositionId.RCM, 0.66f, 0.47f),
                position(LineupPositionId.CAM, 0.50f, 0.32f),
                position(LineupPositionId.LST, 0.38f, 0.16f),
                position(LineupPositionId.RST, 0.62f, 0.16f),
            )

            LineupFormation.F_4_3_3_HOLDING -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.CDM, 0.50f, 0.60f),
                position(LineupPositionId.LCM, 0.34f, 0.45f),
                position(LineupPositionId.RCM, 0.66f, 0.45f),
                position(LineupPositionId.LW, 0.20f, 0.21f),
                position(LineupPositionId.ST, 0.50f, 0.15f),
                position(LineupPositionId.RW, 0.80f, 0.21f),
            )

            LineupFormation.F_4_1_2_1_2_WIDE -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.CDM, 0.50f, 0.60f),
                position(LineupPositionId.LM, 0.18f, 0.46f),
                position(LineupPositionId.RM, 0.82f, 0.46f),
                position(LineupPositionId.CAM, 0.50f, 0.32f),
                position(LineupPositionId.LST, 0.38f, 0.16f),
                position(LineupPositionId.RST, 0.62f, 0.16f),
            )

            LineupFormation.F_4_2_3_1 -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.LDM, 0.38f, 0.59f),
                position(LineupPositionId.RDM, 0.62f, 0.59f),
                position(LineupPositionId.LAM, 0.25f, 0.39f),
                position(LineupPositionId.CAM, 0.50f, 0.36f),
                position(LineupPositionId.RAM, 0.75f, 0.39f),
                position(LineupPositionId.ST, 0.50f, 0.15f),
            )

            LineupFormation.F_4_3_2_1 -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.LCM, 0.25f, 0.55f),
                position(LineupPositionId.CM, 0.50f, 0.52f),
                position(LineupPositionId.RCM, 0.75f, 0.55f),
                position(LineupPositionId.LAM, 0.38f, 0.32f),
                position(LineupPositionId.RAM, 0.62f, 0.32f),
                position(LineupPositionId.ST, 0.50f, 0.15f),
            )

            LineupFormation.F_4_1_4_1 -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.CDM, 0.50f, 0.61f),
                position(LineupPositionId.LM, 0.14f, 0.43f),
                position(LineupPositionId.LCM, 0.38f, 0.46f),
                position(LineupPositionId.RCM, 0.62f, 0.46f),
                position(LineupPositionId.RM, 0.86f, 0.43f),
                position(LineupPositionId.ST, 0.50f, 0.15f),
            )

            LineupFormation.F_4_4_2_HOLDING -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.LDM, 0.38f, 0.58f),
                position(LineupPositionId.RDM, 0.62f, 0.58f),
                position(LineupPositionId.LM, 0.16f, 0.41f),
                position(LineupPositionId.RM, 0.84f, 0.41f),
                position(LineupPositionId.LST, 0.38f, 0.16f),
                position(LineupPositionId.RST, 0.62f, 0.16f),
            )

            LineupFormation.F_4_2_4 -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.LCM, 0.35f, 0.55f),
                position(LineupPositionId.RCM, 0.65f, 0.55f),
                position(LineupPositionId.LW, 0.14f, 0.28f),
                position(LineupPositionId.LST, 0.38f, 0.18f),
                position(LineupPositionId.RST, 0.62f, 0.18f),
                position(LineupPositionId.RW, 0.86f, 0.28f),
            )

            LineupFormation.F_4_1_3_2 -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.CDM, 0.50f, 0.58f),
                position(LineupPositionId.LCM, 0.30f, 0.45f),
                position(LineupPositionId.CAM, 0.50f, 0.31f),
                position(LineupPositionId.RCM, 0.70f, 0.45f),
                position(LineupPositionId.LST, 0.38f, 0.16f),
                position(LineupPositionId.RST, 0.62f, 0.16f),
            )

            LineupFormation.F_4_5_1_FLAT -> goalkeeper() + backFour() + listOf(
                position(LineupPositionId.LM, 0.14f, 0.40f),
                position(LineupPositionId.LCM, 0.36f, 0.44f),
                position(LineupPositionId.CM, 0.50f, 0.60f),
                position(LineupPositionId.RCM, 0.64f, 0.44f),
                position(LineupPositionId.RM, 0.86f, 0.40f),
                position(LineupPositionId.ST, 0.50f, 0.15f),
            )

            LineupFormation.F_5_2_1_2 -> goalkeeper() + backFive() + listOf(
                position(LineupPositionId.LCM, 0.38f, 0.54f),
                position(LineupPositionId.RCM, 0.62f, 0.54f),
                position(LineupPositionId.CAM, 0.50f, 0.34f),
                position(LineupPositionId.LST, 0.38f, 0.16f),
                position(LineupPositionId.RST, 0.62f, 0.16f),
            )

            LineupFormation.F_5_3_2 -> goalkeeper() + backFive() + listOf(
                position(LineupPositionId.LCM, 0.25f, 0.53f),
                position(LineupPositionId.CM, 0.50f, 0.50f),
                position(LineupPositionId.RCM, 0.75f, 0.53f),
                position(LineupPositionId.LST, 0.38f, 0.16f),
                position(LineupPositionId.RST, 0.62f, 0.16f),
            )

            LineupFormation.F_3_4_2_1 -> goalkeeper() + backThree() + listOf(
                position(LineupPositionId.LM, 0.12f, 0.48f),
                position(LineupPositionId.LCM, 0.38f, 0.53f),
                position(LineupPositionId.RCM, 0.62f, 0.53f),
                position(LineupPositionId.RM, 0.88f, 0.48f),
                position(LineupPositionId.LAM, 0.38f, 0.31f),
                position(LineupPositionId.RAM, 0.62f, 0.31f),
                position(LineupPositionId.ST, 0.50f, 0.15f),
            )

            LineupFormation.F_5_2_3 -> goalkeeper() + backFive() + listOf(
                position(LineupPositionId.LCM, 0.35f, 0.55f),
                position(LineupPositionId.RCM, 0.65f, 0.55f),
                position(LineupPositionId.LW, 0.20f, 0.22f),
                position(LineupPositionId.ST, 0.50f, 0.15f),
                position(LineupPositionId.RW, 0.80f, 0.22f),
            )

            LineupFormation.F_5_4_1 -> goalkeeper() + backFive() + listOf(
                position(LineupPositionId.LM, 0.14f, 0.43f),
                position(LineupPositionId.LCM, 0.38f, 0.49f),
                position(LineupPositionId.RCM, 0.62f, 0.49f),
                position(LineupPositionId.RM, 0.86f, 0.43f),
                position(LineupPositionId.ST, 0.50f, 0.15f),
            )

            LineupFormation.F_3_4_3 -> goalkeeper() + backThree() + listOf(
                position(LineupPositionId.LM, 0.12f, 0.48f),
                position(LineupPositionId.LCM, 0.38f, 0.53f),
                position(LineupPositionId.RCM, 0.62f, 0.53f),
                position(LineupPositionId.RM, 0.88f, 0.48f),
                position(LineupPositionId.LW, 0.20f, 0.22f),
                position(LineupPositionId.ST, 0.50f, 0.15f),
                position(LineupPositionId.RW, 0.80f, 0.22f),
            )

            LineupFormation.F_3_1_4_2 -> goalkeeper() + backThree() + listOf(
                position(LineupPositionId.CDM, 0.50f, 0.61f),
                position(LineupPositionId.LM, 0.14f, 0.40f),
                position(LineupPositionId.LCM, 0.38f, 0.45f),
                position(LineupPositionId.RCM, 0.62f, 0.45f),
                position(LineupPositionId.RM, 0.86f, 0.40f),
                position(LineupPositionId.LST, 0.38f, 0.16f),
                position(LineupPositionId.RST, 0.62f, 0.16f),
            )
        }

private fun position(
    id: LineupPositionId,
    x: Float,
    y: Float,
) = LineupFieldPosition(id, x, y)

private fun goalkeeper() = listOf(position(LineupPositionId.GK, 0.50f, 0.92f))

private fun backFour() = listOf(
    position(LineupPositionId.LB, 0.16f, 0.74f),
    position(LineupPositionId.LCB, 0.38f, 0.76f),
    position(LineupPositionId.RCB, 0.62f, 0.76f),
    position(LineupPositionId.RB, 0.84f, 0.74f),
)

private fun backThree() = listOf(
    position(LineupPositionId.LCB, 0.28f, 0.80f),
    position(LineupPositionId.CB, 0.50f, 0.76f),
    position(LineupPositionId.RCB, 0.72f, 0.80f),
)

private fun backFive() = listOf(
    position(LineupPositionId.LB, 0.08f, 0.77f),
    position(LineupPositionId.LCB, 0.28f, 0.80f),
    position(LineupPositionId.CB, 0.50f, 0.76f),
    position(LineupPositionId.RCB, 0.72f, 0.80f),
    position(LineupPositionId.RB, 0.92f, 0.77f),
)
