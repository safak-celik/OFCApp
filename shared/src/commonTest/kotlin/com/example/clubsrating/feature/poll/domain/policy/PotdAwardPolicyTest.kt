package com.example.clubsrating.feature.poll.domain.policy

import com.example.clubsrating.feature.poll.domain.policy.PotdAwardPolicy.Award
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PotdAwardPolicyTest {
    @Test
    fun theCountedWinnerIsStoredWhenNobodyWasAwardedYet() {
        val award = PotdAwardPolicy.decide(awarded = null, counted = "Sam", roundId = "round1", currentRoundId = "round1")

        assertEquals(Award(winner = "Sam", storeWinner = true, updateCurrentWinner = true), award)
    }

    @Test
    fun anAwardedWinnerIsNotReplacedByANewCount() {
        val award = PotdAwardPolicy.decide(awarded = "Kim", counted = "Sam", roundId = "round1", currentRoundId = "round1")

        assertEquals(Award(winner = "Kim", storeWinner = false, updateCurrentWinner = true), award)
    }

    @Test
    fun anAwardedWinnerStaysEvenIfTheVotesAreGone() {
        val award = PotdAwardPolicy.decide(awarded = "Kim", counted = null, roundId = "round1", currentRoundId = "round1")

        assertEquals(Award(winner = "Kim", storeWinner = false, updateCurrentWinner = true), award)
    }

    @Test
    fun aRoundWithoutVotesHasNoWinner() {
        assertNull(PotdAwardPolicy.decide<String>(awarded = null, counted = null, roundId = "round1", currentRoundId = "round1"))
    }

    @Test
    fun anOldRoundDoesNotReplaceTheCurrentWinner() {
        val award = PotdAwardPolicy.decide(awarded = null, counted = "Sam", roundId = "round1", currentRoundId = "round2")

        assertEquals(Award(winner = "Sam", storeWinner = true, updateCurrentWinner = false), award)
    }

    @Test
    fun theCurrentWinnerIsNotTouchedWithoutASession() {
        val award = PotdAwardPolicy.decide(awarded = null, counted = "Sam", roundId = "round1", currentRoundId = null)

        assertEquals(Award(winner = "Sam", storeWinner = true, updateCurrentWinner = false), award)
    }
}
