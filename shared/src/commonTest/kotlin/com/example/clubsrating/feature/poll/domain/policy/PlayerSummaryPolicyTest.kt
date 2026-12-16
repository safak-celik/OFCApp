package com.example.clubsrating.feature.poll.domain.policy

import com.example.clubsrating.feature.poll.domain.model.PlayerRatingEntry
import kotlin.test.Test
import kotlin.test.assertEquals

class PlayerSummaryPolicyTest {
    @Test
    fun totalCountIncludesOutliersButAverageAndRankingUseValidRatings() {
        val entries = listOf(
            PlayerRatingEntry("Alex", 8, "one", "round", 1),
            PlayerRatingEntry("Alex", 8, "two", "round", 2),
            PlayerRatingEntry("Alex", 1, "three", "round", 3),
            PlayerRatingEntry("Sam", 8, "one", "round", 1),
            PlayerRatingEntry("Sam", 8, "two", "round", 2),
            PlayerRatingEntry("Sam", 8, "three", "round", 3),
        )

        val summaries = aggregatePlayerSummaries(entries)

        assertEquals(listOf("Sam", "Alex"), summaries.map { it.playerName })
        assertEquals(3, summaries[1].totalRatingCount)
        assertEquals(2, summaries[1].ratingCount)
        assertEquals(8.0, summaries[1].averageRating)
        assertEquals(3, summaries[0].totalRatingCount)
        assertEquals(3, summaries[0].ratingCount)
    }
}
