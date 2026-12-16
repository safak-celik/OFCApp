package com.example.clubsrating.application

import androidx.navigation3.runtime.NavKey
import com.example.clubsrating.feature.poll.presentation.PollViewState
import com.example.clubsrating.feature.poll.presentation.VotingStatus
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdViewState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VotingInvitationTest {
    private val poll = PollViewState(
        currentPlayerName = "Alex",
        selectedParticipants = listOf("Alex", "Sam"),
        currentPollId = "poll-1",
        pollEndTimeMs = 300_000L,
        votingStatus = VotingStatus(isVotingActive = true, hasUserVoted = false, isVoteStatusResolved = true),
    )
    private val potd = PotdViewState(
        currentPlayerName = "Alex",
        selectedParticipants = listOf("Alex", "Sam"),
        currentPotdId = "potd-1",
        potdEndTimeMs = 0L,
        isVotingActive = true,
        hasUserVoted = false,
        isVoteStatusResolved = true,
    )

    @Test
    fun bothActiveRoundsInviteEligibleUserWithAndWithoutCountdown() {
        assertEquals(
            listOf(
                VotingInvitation(VotingInvitationType.POLL, "poll-1", 300),
                VotingInvitation(VotingInvitationType.POTD, "potd-1", null),
            ),
            activeVotingInvitations(poll, potd, "Alex", nowMs = 0L),
        )
        assertEquals("05:00", formatVotingTime(300))
        assertEquals("04:59", formatVotingTime(299))
        assertEquals("00:09", formatVotingTime(9))
    }

    @Test
    fun onlyUnvotedSelectedUsersReceiveInvitationsBeforeDeadline() {
        assertTrue(activeVotingInvitations(poll, potd, "Sam", 0L).isEmpty())
        assertEquals(activeVotingInvitations(poll, potd, "Alex", 300_000L).single().type, VotingInvitationType.POTD)
        val alreadyVoted = poll.copy(votingStatus = poll.votingStatus.copy(hasUserVoted = true))
        val pendingStatus = poll.copy(votingStatus = poll.votingStatus.copy(isVoteStatusResolved = false))
        assertEquals(listOf(VotingInvitationType.POTD), activeVotingInvitations(alreadyVoted, potd, "Alex", 0L).map { it.type })
        assertEquals(listOf(VotingInvitationType.POTD), activeVotingInvitations(pendingStatus, potd, "Alex", 0L).map { it.type })
        assertEquals(
            listOf(VotingInvitationType.POLL),
            activeVotingInvitations(poll, potd.copy(isVoteStatusResolved = false), "Alex", 0L).map { it.type },
        )
        val excludedPoll = poll.copy(selectedParticipants = listOf("Sam"))
        val excludedPotd = potd.copy(selectedParticipants = listOf("Sam"))
        assertTrue(activeVotingInvitations(excludedPoll, excludedPotd, "Alex", 0L).isEmpty())
        assertTrue(activeVotingInvitations(poll, potd, "", 0L).isEmpty())
        assertEquals(
            listOf(VotingInvitationType.POTD),
            activeVotingInvitations(poll.copy(currentPollId = ""), potd, "Alex", 0L).map { it.type },
        )
    }

    @Test
    fun creatorsDoNotReceiveInvitationsForTheirOwnRounds() {
        assertTrue(
            activeVotingInvitations(
                poll.copy(creatorPlayerName = "Alex"),
                potd.copy(creatorPlayerName = "Alex"),
                "Alex",
                0L,
            ).isEmpty(),
        )
        assertEquals(
            listOf(VotingInvitationType.POTD),
            activeVotingInvitations(poll.copy(creatorPlayerName = "Alex"), potd, "Alex", 0L).map { it.type },
        )
        assertEquals(
            listOf(VotingInvitationType.POLL),
            activeVotingInvitations(poll, potd.copy(creatorPlayerName = "Alex"), "Alex", 0L).map { it.type },
        )
    }

    @Test
    fun otherHostsStillReceiveInvitationsForRoundsCreatedBySomeoneElse() {
        assertEquals(
            listOf(VotingInvitationType.POLL, VotingInvitationType.POTD),
            activeVotingInvitations(
                poll.copy(creatorPlayerName = "Sam", isCurrentUserHost = true),
                potd.copy(creatorPlayerName = "Sam", isCurrentUserHost = true),
                "Alex",
                0L,
            ).map { it.type },
        )
    }

    @Test
    fun votingLinkNavigatesDirectlyWithoutStackingDuplicateVoteScreens() {
        val backStack = mutableListOf<NavKey>(HomeScreenRoute, PollScreenRoute)
        navigateToVote(backStack, SurveyScreenRoute)
        assertEquals(listOf<NavKey>(HomeScreenRoute, PollScreenRoute, SurveyScreenRoute), backStack)
        backStack.add(PotdScreenRoute)
        navigateToVote(backStack, SurveyScreenRoute)
        assertEquals(listOf<NavKey>(HomeScreenRoute, PollScreenRoute, SurveyScreenRoute), backStack)
        navigateToVote(backStack, PotdVoteRoute)
        assertEquals(listOf<NavKey>(HomeScreenRoute, PollScreenRoute, SurveyScreenRoute, PotdVoteRoute), backStack)
        navigateToVote(backStack, PotdVoteRoute)
        assertEquals(1, backStack.count { it == PotdVoteRoute })
    }
}
