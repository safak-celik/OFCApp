package com.example.clubsrating.feature.poll.domain.policy

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VotingQuorumPolicyTest {
    @Test
    fun onlySelectedParticipantsWithAnAccountAreExpectedToVote() {
        val selected = (1..10).map { "P$it" }
        val registered = (1..8).map { "p$it" } + "Other"

        val expected = VotingQuorumPolicy.expectedVoters(selected, registered)

        assertEquals((1..8).map { "P$it" }.toSet(), expected)
    }

    @Test
    fun theRoundCompletesWhenAllRegisteredSelectedPlayersVotedEvenIfOthersHaveNoApp() {
        val expected = VotingQuorumPolicy.expectedVoters((1..10).map { "P$it" }, (1..8).map { "P$it" })

        assertFalse(VotingQuorumPolicy.isComplete(expected, (1..7).map { "P$it" }))
        assertTrue(VotingQuorumPolicy.isComplete(expected, (1..8).map { "P$it" }))
    }

    @Test
    fun unknownRegistrationFallsBackToAllSelectedParticipants() {
        val expected = VotingQuorumPolicy.expectedVoters(listOf("A", "B"), emptyList())

        assertEquals(setOf("A", "B"), expected)
    }

    @Test
    fun aRoundWithoutExpectedVotersNeverEndsItself() {
        val expected = VotingQuorumPolicy.expectedVoters(listOf("A"), listOf("B"))

        assertFalse(VotingQuorumPolicy.isComplete(expected, listOf("B")))
    }
}
