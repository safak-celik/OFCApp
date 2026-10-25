package com.example.ofcapp.application

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.ofcapp.firebase.PollViewState
import com.example.ofcapp.firebase.PotdViewState
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.button_close
import ofcapp.composeapp.generated.resources.voting_invitation_join
import ofcapp.composeapp.generated.resources.voting_invitation_poll
import ofcapp.composeapp.generated.resources.voting_invitation_poll_timed
import ofcapp.composeapp.generated.resources.voting_invitation_potd
import ofcapp.composeapp.generated.resources.voting_invitation_potd_timed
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

    Surface(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 8.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(message, modifier = Modifier.weight(1f).padding(end = 4.dp), style = MaterialTheme.typography.bodyMedium)
                IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.button_close))
                }
            }
            Text(
                text = stringResource(Res.string.voting_invitation_join),
                modifier = Modifier.clickable(onClick = onJoin),
                style = MaterialTheme.typography.labelLarge,
                textDecoration = TextDecoration.Underline,
            )
        }
    }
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
