package com.example.ofcapp.presentation.poll.playeroftheday

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.components.AppStateHeader
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PotdAction
import com.example.ofcapp.firebase.PotdActionState
import com.example.ofcapp.firebase.PotdEvent
import com.example.ofcapp.firebase.PotdViewModel
import com.example.ofcapp.firebase.PotdViewState
import com.example.ofcapp.presentation.previewPotdState
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ScreenPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.common_loading_check_host
import ofcapp.composeapp.generated.resources.common_loading_check_vote_status
import ofcapp.composeapp.generated.resources.potd_end_loading
import ofcapp.composeapp.generated.resources.potd_end_now
import ofcapp.composeapp.generated.resources.potd_not_eligible
import ofcapp.composeapp.generated.resources.potd_running_title
import ofcapp.composeapp.generated.resources.potd_thanks_voted
import ofcapp.composeapp.generated.resources.potd_wait_desc
import ofcapp.composeapp.generated.resources.potd_wait_host
import org.jetbrains.compose.resources.stringResource

@Composable
fun PotdScreen(
    onNavigateToVoteScreen: () -> Unit,
    viewModel: PotdViewModel,
) {
    TrackScreenView(AnalyticsScreen.POTD)

    val state = viewModel.state

    LaunchedEffect(state.actionState) {
        when (state.actionState) {
            is PotdActionState.Success,
            is PotdActionState.Failure,
            -> viewModel.onEvent(PotdEvent.ConsumeActionState)
            else -> Unit
        }
    }

    LaunchedEffect(
        state.isVotingActive,
        state.isVoteStatusResolved,
        state.hasUserVoted,
        state.isCurrentUserSelectedParticipant,
    ) {
        if (
            state.isVotingActive &&
            state.isVoteStatusResolved &&
            !state.hasUserVoted &&
            state.isCurrentUserSelectedParticipant
        ) {
            onNavigateToVoteScreen()
        }
    }

    PotdScreenContent(state, viewModel::onEvent)
}

@Composable
private fun PotdScreenContent(
    state: PotdViewState,
    onEvent: (PotdEvent) -> Unit,
) {
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current
    val isEndLoading = state.actionState is PotdActionState.Loading && state.actionState.action == PotdAction.END_POTD

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(bottom = DimensionsImplementation.spacing.spacingS + floatingBottomBarInset),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingM, Alignment.Top),
        ) {
            when {
                !state.isHostStatusResolved -> {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                    Text(stringResource(Res.string.common_loading_check_host))
                }

                state.hasUserVoted -> {
                    Text(
                        text = stringResource(Res.string.potd_thanks_voted),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                }

                state.isVotingActive && state.isCurrentUserHost -> {
                    Text(
                        text = stringResource(Res.string.potd_running_title),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
                    PrimaryButton(
                        text =
                        if (isEndLoading) {
                            stringResource(Res.string.potd_end_loading)
                        } else {
                            stringResource(Res.string.potd_end_now)
                        },
                        onClick = { onEvent(PotdEvent.EndPotdAsHost) },
                        enabled = !isEndLoading,
                    )
                }

                !state.isVotingActive -> {
                    AppStateHeader(
                        title = stringResource(Res.string.potd_wait_host),
                        description = stringResource(Res.string.potd_wait_desc),
                        icon = Icons.Rounded.EmojiEvents,
                    )
                }

                !state.isVoteStatusResolved -> {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                    Text(stringResource(Res.string.common_loading_check_vote_status))
                }

                !state.isCurrentUserSelectedParticipant -> {
                    Text(
                        stringResource(Res.string.potd_not_eligible),
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun PotdScreenStatusPreview() {
    AppPreview { PotdScreenContent(previewPotdState(), {}) }
}

@ScreenPreviews
@Composable
private fun PotdScreenWaitingPreview() {
    AppPreview { PotdScreenContent(previewPotdState().copy(isVotingActive = false, isCurrentUserHost = false), {}) }
}

@ScreenPreviews
@Composable
private fun PotdScreenVotedPreview() {
    AppPreview { PotdScreenContent(previewPotdState().copy(hasUserVoted = true), {}) }
}
