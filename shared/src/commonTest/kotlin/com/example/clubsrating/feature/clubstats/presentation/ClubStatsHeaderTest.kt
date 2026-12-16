package com.example.clubsrating.feature.clubstats.presentation

import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import com.example.clubsrating.feature.clubstats.domain.model.winRatePercent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ClubStatsHeaderTest {
    @Test
    fun winRateUsesTheReportedMatchTotalAndRoundsToAWholePercent() {
        assertEquals(50, ClubStats("Club", totalMatches = 20, wins = 10, draws = 2, losses = 3).winRatePercent())
        assertEquals(33, ClubStats("Club", totalMatches = 3, wins = 1, draws = 1, losses = 1).winRatePercent())
        assertEquals(67, ClubStats("Club", totalMatches = 3, wins = 2, draws = 0, losses = 1).winRatePercent())
        assertEquals(100, ClubStats("Club", totalMatches = 10, wins = 10, draws = 0, losses = 0).winRatePercent())
        assertEquals(0, ClubStats("Club", totalMatches = 10, wins = 0, draws = 3, losses = 7).winRatePercent())
    }

    @Test
    fun aClubWithoutMatchesHasNoWinRate() {
        assertNull(ClubStats("Club", totalMatches = 0, wins = 0, draws = 0, losses = 0).winRatePercent())
    }
}
