package com.example.clubsrating.feature.poll.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.error_sheet_unknown_desc
import com.example.clubsrating.components.error.ReportActionError
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdAction
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdEvent
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdViewModel

/**
 * Shows failed poll and POTD actions in the error sheet. The view models are shared by several screens, so this is
 * placed once next to them instead of in each screen.
 */
@Composable
fun VotingErrorReports(
    pollViewModel: PollViewModel,
    potdViewModel: PotdViewModel,
) {
    val poll by remember(pollViewModel) { derivedStateOf { pollViewModel.state.failedAction } }
    val pollRetry = poll?.action?.retryEvent()
    ReportActionError(
        key = "poll_action",
        error = poll?.let { screenErrorFor(it.failure.error, isListener = it.action == PollAction.OBSERVE_POLL) },
        occurrence = poll?.failure?.id,
        onDismiss = { pollViewModel.onEvent(PollEvent.DismissActionError) },
        onRetry = pollRetry?.let { event -> { pollViewModel.onEvent(event) } },
    )

    val potd by remember(potdViewModel) { derivedStateOf { potdViewModel.state.failedAction } }
    val potdRetry = potd?.action?.retryEvent()
    ReportActionError(
        key = "potd_action",
        error = potd?.let { screenErrorFor(it.failure.error, isListener = it.action == PotdAction.OBSERVE_POTD) },
        occurrence = potd?.failure?.id,
        onDismiss = { potdViewModel.onEvent(PotdEvent.DismissActionError) },
        onRetry = potdRetry
            ?.takeUnless { potd?.failure?.error == AppError.SEND_PENDING }
            ?.let { event -> { potdViewModel.onEvent(event) } },
    )
}

/** A failed live listener is a loading problem, so it must not read "something went wrong while sending". */
private fun screenErrorFor(
    error: AppError,
    isListener: Boolean,
) = ScreenError(
    error = error,
    isAction = !isListener,
    description = Res.string.error_sheet_unknown_desc.takeIf { isListener && error == AppError.UNKNOWN },
)

/** What "try again" does. Deleting all ratings is not repeated from an error sheet. */
internal fun PollAction.retryEvent(): PollEvent? = when (this) {
    PollAction.START_POLL -> PollEvent.StartPollAsHost
    PollAction.END_POLL -> PollEvent.EndPollAsHost
    PollAction.SUBMIT_RATINGS, PollAction.OBSERVE_POLL, PollAction.RESET_RATINGS -> null
}

internal fun PotdAction.retryEvent(): PotdEvent? = when (this) {
    PotdAction.START_POTD -> PotdEvent.StartPotdAsHost
    PotdAction.END_POTD -> PotdEvent.EndPotdAsHost
    PotdAction.SUBMIT_VOTE -> PotdEvent.SubmitVote
    PotdAction.OBSERVE_POTD -> null
}
