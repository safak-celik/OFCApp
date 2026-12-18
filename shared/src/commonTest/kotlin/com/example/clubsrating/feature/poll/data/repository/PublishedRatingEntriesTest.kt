package com.example.clubsrating.feature.poll.data.repository

import com.example.clubsrating.feature.poll.domain.policy.RatingOutlierPolicy
import com.example.clubsrating.feature.poll.domain.policy.aggregatePlayerSummaries
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PublishedRatingEntriesTest {
    @Test
    fun everyPublishedRatingBecomesAnEntryOfItsPlayerAndRound() {
        val entries = publishedRatingEntries("round1", 1000L, mapOf("Sam" to listOf(10L, 7L, 4L), "Kim" to listOf(8L, 8L, 6L)))

        assertEquals(listOf(10, 7, 4), entries.filter { it.playerName == "Sam" }.map { it.rating })
        assertEquals(listOf(8, 8, 6), entries.filter { it.playerName == "Kim" }.map { it.rating })
        assertTrue(entries.all { it.pollId == "round1" && it.createdAtMs == 1000L })
    }

    @Test
    fun equalRatingsStayDistinctEntries() {
        val entries = publishedRatingEntries("round1", 1000L, mapOf("Sam" to listOf(8L, 8L, 8L)))

        assertEquals(3, entries.map(RatingOutlierPolicy::entryKey).toSet().size)
    }

    @Test
    fun theOutlierRuleStillAppliesToPublishedRatings() {
        val summary = aggregatePlayerSummaries(publishedRatingEntries("round1", 1000L, mapOf("Sam" to listOf(10L, 10L, 10L, 3L)))).single()

        assertEquals(3, summary.ratingCount)
        assertEquals(4, summary.totalRatingCount)
        assertEquals(10.0, summary.averageRating)
    }

    @Test
    fun aRoundWithoutPublishedPlayersHasNoEntries() {
        assertTrue(publishedRatingEntries("round1", 1000L, emptyMap()).isEmpty())
    }

    @Test
    fun aDocumentThatCannotBeReadGivesNoEntries() {
        assertTrue(entriesOrNone { error("ratings is missing") }.isEmpty())
        assertTrue(entriesOrNone { throw IllegalArgumentException("wrong type") }.isEmpty())
    }

    @Test
    fun aReadableDocumentKeepsItsEntries() {
        val entries = entriesOrNone { publishedRatingEntries("round1", 1000L, mapOf("Sam" to listOf(9L))) }

        assertEquals(listOf(9), entries.map { it.rating })
    }

    @Test
    fun oneBrokenRoundDoesNotHideTheOthers() {
        val rounds = listOf<() -> List<com.example.clubsrating.feature.poll.domain.model.PlayerRatingEntry>>(
            { publishedRatingEntries("r1", 1L, mapOf("Sam" to listOf(8L))) },
            { error("broken") },
            { publishedRatingEntries("r3", 3L, mapOf("Sam" to listOf(6L))) },
        )

        assertEquals(listOf(8, 6), rounds.flatMap { read -> entriesOrNone(read) }.map { it.rating })
    }
}
