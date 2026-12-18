package com.example.clubsrating.application

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.voting_invitation_join
import clubsrating.composeapp.generated.resources.voting_invitation_poll
import clubsrating.composeapp.generated.resources.voting_invitation_poll_timed
import clubsrating.composeapp.generated.resources.voting_invitation_potd
import clubsrating.composeapp.generated.resources.voting_invitation_potd_timed
import com.example.clubsrating.components.NotificationBanner
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.feature.poll.presentation.PollViewState
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdViewState
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

internal enum class VotingInvitationType { POLL, POTD }

internal data class VotingInvitation(val type: VotingInvitationType, val roundId: String, val secondsRemaining: Int?)

internal fun activeVotingInvitations(
    poll: PollViewState,
    potd: PotdViewState,
    playerName: String,
    nowMs: Long = Clock.System.now().toEpochMilliseconds(),
): List<VotingInvitation> = buildList {
    if (playerName.isBlank()) return@buildList
    val pollStatus = poll.votingStatus
    if (poll.currentPlayerName == playerName &&
        poll.creatorPlayerName != playerName &&
        poll.isCurrentUserSelectedParticipant &&
        pollStatus.isVotingActive &&
        pollStatus.isVoteStatusResolved &&
        !pollStatus.hasUserVoted
    ) {
        poll.currentPollId?.takeIf { it.isNotBlank() }?.let { id ->
            if (poll.pollEndTimeMs == 0L || poll.pollEndTimeMs > nowMs) {
                add(VotingInvitation(VotingInvitationType.POLL, id, remainingSeconds(poll.pollEndTimeMs, nowMs)))
            }
        }
    }
    if (potd.currentPlayerName == playerName &&
        potd.creatorPlayerName != playerName &&
        potd.isCurrentUserSelectedParticipant &&
        potd.isVotingActive &&
        potd.isVoteStatusResolved &&
        !potd.hasUserVoted
    ) {
        potd.currentPotdId?.takeIf { it.isNotBlank() }?.let { id ->
            if (potd.potdEndTimeMs == 0L || potd.potdEndTimeMs > nowMs) {
                add(VotingInvitation(VotingInvitationType.POTD, id, remainingSeconds(potd.potdEndTimeMs, nowMs)))
            }
        }
    }
}

private fun remainingSeconds(
    endTimeMs: Long,
    nowMs: Long,
): Int? = if (endTimeMs == 0L) null else ((endTimeMs - nowMs + 999L) / 1000L).toInt()

internal fun formatVotingTime(seconds: Int): String = "${(seconds / 60).toString().padStart(2, '0')}:${(seconds % 60).toString().padStart(2, '0')}"

@Composable
internal fun VotingInvitationBanner(
    invitation: VotingInvitation,
    onJoin: () -> Unit,
    onDismiss: () -> Unit,
) {
    val message =
        when (invitation.type) {
            VotingInvitationType.POLL ->
                invitation.secondsRemaining?.let { stringResource(Res.string.voting_invitation_poll_timed, formatVotingTime(it)) }
                    ?: stringResource(Res.string.voting_invitation_poll)
            VotingInvitationType.POTD ->
                invitation.secondsRemaining?.let { stringResource(Res.string.voting_invitation_potd_timed, formatVotingTime(it)) }
                    ?: stringResource(Res.string.voting_invitation_potd)
        }

    val announcement =
        stringResource(if (invitation.type == VotingInvitationType.POLL) Res.string.voting_invitation_poll else Res.string.voting_invitation_potd)

    NotificationBanner(
        modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS),
        message = message,
        announcement = announcement,
        actionLabel = stringResource(Res.string.voting_invitation_join),
        onAction = onJoin,
        onDismiss = onDismiss,
        icon = Icons.Rounded.HowToVote,
    )
}

@ComponentPreviews
@Composable
private fun VotingInvitationPollPreview() {
    AppPreview {
        VotingInvitationBanner(VotingInvitation(VotingInvitationType.POLL, "poll-1", 283), onJoin = {}, onDismiss = {})
    }
}

@ComponentPreviews
@Composable
private fun VotingInvitationPotdPreview() {
    AppPreview {
        VotingInvitationBanner(VotingInvitation(VotingInvitationType.POTD, "potd-1", null), onJoin = {}, onDismiss = {})
    }
}
