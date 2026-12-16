package com.example.clubsrating.feature.poll.domain.policy

import kotlinx.coroutines.test.runTest
import kotlin.coroutines.cancellation.CancellationException
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VotingAutoEndPolicyTest {
    @Test
    fun aMembersLastVoteDoesNotTryToEndTheRound() = runTest {
        var attempted = false

        VotingAutoEndPolicy.afterVote(isHost = false) { attempted = true }

        assertFalse(attempted)
    }

    @Test
    fun aHostsLastVoteTriesToEndTheRound() = runTest {
        var attempted = false

        VotingAutoEndPolicy.afterVote(isHost = true) { attempted = true }

        assertTrue(attempted)
    }

    @Test
    fun aFailedAutoEndDoesNotFailTheVote() = runTest {
        VotingAutoEndPolicy.afterVote(isHost = true) { error("permission denied") }
    }

    @Test
    fun cancellationIsNotSwallowed() = runTest {
        assertFailsWith<CancellationException> {
            VotingAutoEndPolicy.afterVote(isHost = true) { throw CancellationException("left the screen") }
        }
    }
}
