package com.example.clubsrating.components

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.button_cancel
import clubsrating.composeapp.generated.resources.end_voting_confirm_action
import clubsrating.composeapp.generated.resources.end_voting_confirm_poll_title
import clubsrating.composeapp.generated.resources.end_voting_confirm_potd_title
import clubsrating.composeapp.generated.resources.end_voting_confirm_text
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import org.jetbrains.compose.resources.stringResource

enum class EndVotingKind { POLL, PLAYER_OF_THE_DAY }

/** Ending a vote closes it for the whole team, so a host confirms it first. */
@Composable
fun EndVotingConfirmationDialog(
    kind: EndVotingKind,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    when (kind) {
                        EndVotingKind.POLL -> Res.string.end_voting_confirm_poll_title
                        EndVotingKind.PLAYER_OF_THE_DAY -> Res.string.end_voting_confirm_potd_title
                    },
                ),
                modifier = Modifier.semantics { heading() },
            )
        },
        text = { Text(stringResource(Res.string.end_voting_confirm_text)) },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    onConfirm()
                },
                modifier = Modifier.focusRing(CircleShape),
            ) {
                Text(stringResource(Res.string.end_voting_confirm_action), color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.focusRing(CircleShape)) { Text(stringResource(Res.string.button_cancel)) }
        },
    )
}

@ComponentPreviews
@Composable
private fun EndPollConfirmationPreview() {
    AppPreview { EndVotingConfirmationDialog(EndVotingKind.POLL, onConfirm = {}, onDismiss = {}) }
}

@ComponentPreviews
@Composable
private fun EndPotdConfirmationPreview() {
    AppPreview { EndVotingConfirmationDialog(EndVotingKind.PLAYER_OF_THE_DAY, onConfirm = {}, onDismiss = {}) }
}
