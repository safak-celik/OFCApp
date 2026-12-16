package com.example.clubsrating.feature.clubstats.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ClubMatchPlayerStatsTest {
    @Test
    fun passSuccessRateRoundsCompletedPassesAsPercentage() {
        assertEquals(88, player(23, 26).passSuccessRate)
        assertEquals(0, player(0, 10).passSuccessRate)
        assertEquals(100, player(10, 10).passSuccessRate)
    }

    @Test
    fun passSuccessRateIsUnavailableForMissingOrInvalidCounts() {
        assertNull(player(null, 10).passSuccessRate)
        assertNull(player(5, null).passSuccessRate)
        assertNull(player(0, 0).passSuccessRate)
        assertNull(player(11, 10).passSuccessRate)
        assertNull(player(-1, 10).passSuccessRate)
    }

    private fun player(
        completed: Int?,
        attempted: Int?,
    ): ClubMatchPlayerStats = ClubMatchPlayerStats(
        name = "Player",
        position = null,
        secondsPlayed = null,
        rating = null,
        goals = null,
        assists = null,
        shots = null,
        passesMade = completed,
        passAttempts = attempted,
        saves = null,
        redCards = null,
        isManOfTheMatch = false,
    )

    @Test
    fun tackleSuccessRateRoundsSuccessfulTacklesAsPercentage() {
        assertEquals(67, player(null, null).copy(tacklesMade = 2, tackleAttempts = 3).tackleSuccessRate)
        assertEquals(0, player(null, null).copy(tacklesMade = 0, tackleAttempts = 10).tackleSuccessRate)
        assertEquals(100, player(null, null).copy(tacklesMade = 10, tackleAttempts = 10).tackleSuccessRate)
    }

    @Test
    fun tackleSuccessRateIsUnavailableForMissingOrInvalidCounts() {
        listOf(
            null to 10,
            5 to null,
            0 to 0,
            11 to 10,
            -1 to 10,
            0 to -1,
        ).forEach { (completed, attempted) ->
            assertNull(player(null, null).copy(tacklesMade = completed, tackleAttempts = attempted).tackleSuccessRate)
        }
    }
}
