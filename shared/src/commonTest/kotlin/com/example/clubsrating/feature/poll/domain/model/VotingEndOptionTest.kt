package com.example.clubsrating.feature.poll.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VotingEndOptionTest {
    @Test
    fun durationsMatchHostChoices() {
        assertEquals(listOf(300_000L, 0L), VotingEndOption.entries.map { it.durationMs })
    }

    @Test
    fun untimedRoundsRemainActiveUntilEndedButTimedRoundsStopAtDeadline() {
        assertTrue(isVotingSessionActive(true, 0L, 1_000L))
        assertTrue(isVotingSessionActive(true, 1_001L, 1_000L))
        assertFalse(isVotingSessionActive(true, 1_000L, 1_000L))
        assertFalse(isVotingSessionActive(false, 0L, 1_000L))
    }
}
