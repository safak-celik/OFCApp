package com.example.clubsrating.presentation.lineup

import kotlin.test.Test
import kotlin.test.assertEquals

class LineupFilledPositionsTest {
    private val formation = LineupFormation.F_4_3_3
    private val empty = previewLineupState(formation).copy(fieldPositions = emptyMap())
    private val player = LineupPlayer(id = "alex", name = "Alex", position = "ST")

    @Test
    fun anEmptyFieldHasNoFilledPositions() {
        assertEquals(0, empty.filledPositionCount)
    }

    @Test
    fun everyAssignedPositionOfTheFormationCounts() {
        val positions = formation.fieldPositions.take(3).map { it.positionId }
        val state = empty.copy(fieldPositions = positions.associateWith { player.copy(id = it.name) })
        assertEquals(3, state.filledPositionCount)
    }

    @Test
    fun aPlayerOnAPositionTheFormationDoesNotHaveDoesNotCount() {
        val foreign = LineupPositionId.entries.first { id -> formation.fieldPositions.none { it.positionId == id } }
        assertEquals(0, empty.copy(fieldPositions = mapOf(foreign to player)).filledPositionCount)
    }
}
