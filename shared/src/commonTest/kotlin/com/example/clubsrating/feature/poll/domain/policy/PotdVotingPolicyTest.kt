package com.example.clubsrating.feature.poll.domain.policy

import kotlin.test.Test
import kotlin.test.assertTrue

class PotdVotingPolicyTest {
    private val participants = listOf("Alex", "Sam")

    @Test
    fun voteRequiresAnEligibleParticipantAndDifferentPlayer() {
        assertTrue(PotdVotingPolicy.validateVote("Alex", "Sam", participants, false).isSuccess)
        assertTrue(PotdVotingPolicy.validateVote("Guest", "Sam", participants, false).isFailure)
        assertTrue(PotdVotingPolicy.validateVote("Alex", "Alex", participants, false).isFailure)
        assertTrue(PotdVotingPolicy.validateVote("Alex", "Sam", participants, true).isFailure)
    }
}
