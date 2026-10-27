package com.example.ofcapp.presentation.lineup

import kotlin.test.Test
import kotlin.test.assertEquals

class LineupModelsTest {
    @Test
    fun fourFourTwoUsesRequestedPlayersAndRoles() {
        val positions = LineupFormation.F_4_4_2.fieldPositions

        assertEquals("4-4-2", LineupFormation.F_4_4_2.label)
        assertEquals(11, positions.size)
        assertEquals(
            listOf(
                LineupPositionId.GK,
                LineupPositionId.LB,
                LineupPositionId.LCB,
                LineupPositionId.RCB,
                LineupPositionId.RB,
                LineupPositionId.LM,
                LineupPositionId.CAM,
                LineupPositionId.CDM,
                LineupPositionId.RM,
                LineupPositionId.LST,
                LineupPositionId.RST,
            ),
            positions.map { it.positionId },
        )
    }
}
