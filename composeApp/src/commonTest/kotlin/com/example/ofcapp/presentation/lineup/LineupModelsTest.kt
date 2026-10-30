package com.example.ofcapp.presentation.lineup

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LineupModelsTest {
    @Test
    fun fourFourTwoUsesRequestedPlayersAndRoles() {
        val positions = LineupFormation.F_4_4_2.fieldPositions

        assertEquals("4-4-2 (1)", LineupFormation.F_4_4_2.label)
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

    @Test
    fun allFc27ClubsFormationsFromReferenceAreAvailable() {
        val expectedLabels = setOf(
            "4-2-1-3",
            "4-3-1-2",
            "4-4-1-1",
            "4-1-2-1-2 Narrow",
            "4-3-3 Holding",
            "4-3-3 Attack",
            "4-2-3-1 Wide",
            "4-4-2",
            "4-1-2-1-2 Wide",
            "4-2-3-1",
            "4-3-2-1",
            "4-1-4-1",
            "4-3-3 Defend",
            "4-2-2-2",
            "4-3-3",
            "4-4-2 Holding",
            "4-2-4",
            "4-1-3-2",
            "4-5-1 Attack",
            "3-5-2",
            "4-5-1 Flat",
            "5-2-1-2",
            "3-4-1-2",
            "5-3-2",
            "3-4-2-1",
            "5-2-3",
            "5-4-1",
            "3-4-3",
            "3-1-4-2",
        )

        assertTrue(LineupFormation.entries.map { it.label }.containsAll(expectedLabels))
    }

    @Test
    fun everyFormationHasElevenUniqueFieldPositions() {
        LineupFormation.entries.forEach { formation ->
            val positions = formation.fieldPositions
            assertEquals(11, positions.size, formation.label)
            assertEquals(11, positions.map { it.positionId }.distinct().size, formation.label)
        }
    }

    @Test
    fun narrowAndWideFourTwoThreeOnePreviewsUseTheirOwnFormation() {
        val widePreview = previewLineupState(LineupFormation.F_4_2_3_1_WIDE)
        val narrowPreview = previewLineupState(LineupFormation.F_4_2_3_1)

        assertEquals(LineupFormation.F_4_2_3_1_WIDE, widePreview.selectedFormation)
        assertEquals(LineupFormation.F_4_2_3_1, narrowPreview.selectedFormation)
        assertTrue(widePreview.formationPositions != narrowPreview.formationPositions)
        assertTrue(widePreview.formationPositions.any { it.positionId == LineupPositionId.LM })
        assertTrue(narrowPreview.formationPositions.any { it.positionId == LineupPositionId.LAM })
    }
}
