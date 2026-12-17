package com.example.clubsrating.presentation.home

import com.example.clubsrating.feature.poll.presentation.PollViewState
import com.example.clubsrating.feature.poll.presentation.VotingStatus
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdViewState
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HomeVotingUiStateTest {
    private val running = VotingStatus(isVotingActive = true, hasUserVoted = false, isVoteStatusResolved = true)
    private val poll = PollViewState(currentPlayerName = "Alex", selectedParticipants = listOf("Alex"), votingStatus = running)
    private val idlePoll = poll.copy(votingStatus = VotingStatus.idle())
    private val potd =
        PotdViewState(currentPlayerName = "Alex", selectedParticipants = listOf("Alex"), isVotingActive = true, isVoteStatusResolved = true)
    private val idlePotd = potd.copy(isVotingActive = false)

    @Test
    fun nothingIsHighlightedWithoutARunningVote() {
        val state = homeVotingUiState(idlePoll, idlePotd)

        assertFalse(state.isVotingActive)
        assertFalse(state.isVoteMissing)
    }

    @Test
    fun aParticipantWhoHasNotVotedIsMissingInThePoll() {
        val state = homeVotingUiState(poll, idlePotd)

        assertTrue(state.isPollVoteMissing)
        assertFalse(state.isPotdVoteMissing)
    }

    @Test
    fun aParticipantWhoHasNotVotedIsMissingInThePotd() {
        val state = homeVotingUiState(idlePoll, potd)

        assertTrue(state.isPotdVoteMissing)
        assertFalse(state.isPollVoteMissing)
    }

    @Test
    fun afterVotingTheVoteIsStillActiveButNotMissing() {
        val state = homeVotingUiState(poll.copy(votingStatus = running.copy(hasUserVoted = true)), potd.copy(hasUserVoted = true))

        assertTrue(state.isVotingActive)
        assertFalse(state.isVoteMissing)
    }

    @Test
    fun nothingIsMissingWhileTheVoteStatusIsLoading() {
        val state = homeVotingUiState(
            poll.copy(votingStatus = running.copy(isVoteStatusResolved = false)),
            potd.copy(isVoteStatusResolved = false),
        )

        assertFalse(state.isVoteMissing)
    }

    @Test
    fun nothingIsMissingForSomeoneWhoDoesNotTakePart() {
        val state = homeVotingUiState(poll.copy(selectedParticipants = listOf("Sam")), potd.copy(selectedParticipants = listOf("Sam")))

        assertTrue(state.isVotingActive)
        assertFalse(state.isVoteMissing)
    }

    @Test
    fun oneOpenVoteIsEnoughWhenBothRun() {
        val state = homeVotingUiState(poll.copy(votingStatus = running.copy(hasUserVoted = true)), potd)

        assertTrue(state.isVoteMissing)
        assertFalse(state.isPollVoteMissing)
    }
}
