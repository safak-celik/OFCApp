package com.example.clubsrating.feature.poll.presentation

import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdAction
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class VotingErrorReportsTest {
    @Test
    fun startingAndEndingAPollCanBeRetried() {
        assertEquals(PollEvent.StartPollAsHost, PollAction.START_POLL.retryEvent())
        assertEquals(PollEvent.EndPollAsHost, PollAction.END_POLL.retryEvent())
    }

    @Test
    fun deletingAllRatingsIsNeverRepeatedFromTheErrorSheet() {
        assertNull(PollAction.RESET_RATINGS.retryEvent())
    }

    @Test
    fun aPotdVoteCanBeRetried() {
        assertEquals(PotdEvent.SubmitVote, PotdAction.SUBMIT_VOTE.retryEvent())
    }

    @Test
    fun aFailedListenerOffersNoRetry() {
        assertNull(PollAction.OBSERVE_POLL.retryEvent())
        assertNull(PotdAction.OBSERVE_POTD.retryEvent())
    }
}
