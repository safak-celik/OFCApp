package com.example.clubsrating.feature.poll.presentation.playeroftheday

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.common_loading_check_host
import clubsrating.composeapp.generated.resources.common_loading_check_vote_status
import clubsrating.composeapp.generated.resources.poll_not_eligible_desc
import clubsrating.composeapp.generated.resources.potd_end_loading
import clubsrating.composeapp.generated.resources.potd_end_now
import clubsrating.composeapp.generated.resources.potd_not_eligible
import clubsrating.composeapp.generated.resources.potd_running_desc
import clubsrating.composeapp.generated.resources.potd_running_title
import clubsrating.composeapp.generated.resources.potd_thanks_voted
import clubsrating.composeapp.generated.resources.potd_thanks_voted_desc
import clubsrating.composeapp.generated.resources.potd_wait_desc
import clubsrating.composeapp.generated.resources.potd_wait_host
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.application.LocalFloatingBottomBarInset
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.EndVotingConfirmationDialog
import com.example.clubsrating.components.EndVotingKind
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.dimensions.VerticalSpacerXXS
import com.example.clubsrating.presentation.previewPotdState
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

@Composable
fun PotdScreen(
    onNavigateToVoteScreen: () -> Unit,
    viewModel: PotdViewModel,
) {
    TrackScreenView(AnalyticsScreen.POTD)

    val state by remember(viewModel) {
        derivedStateOf {
            viewModel.state.toPotdScreenUiState()
        }
    }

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
internal fun PotdScreenContent(
    state: PotdScreenUiState,
    onEvent: (PotdEvent) -> Unit,
) {
    var isConfirmingEnd by remember { mutableStateOf(false) }
    if (isConfirmingEnd) {
        EndVotingConfirmationDialog(
            kind = EndVotingKind.PLAYER_OF_THE_DAY,
            onConfirm = { onEvent(PotdEvent.EndPotdAsHost) },
            onDismiss = { isConfirmingEnd = false },
        )
    }
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current
    val isEndLoading = state.actionState is PotdActionState.Loading && state.actionState.action == PotdAction.END_POTD

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    top = DimensionsImplementation.spacing.spacingS,
                    bottom = DimensionsImplementation.spacing.spacingS + floatingBottomBarInset,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingM, Alignment.Top),
        ) {
            when {
                !state.isHostStatusResolved -> {
                    CircularProgressIndicator()
                    VerticalSpacerXXS()
                    Text(stringResource(Res.string.common_loading_check_host))
                }

                state.hasUserVoted -> {
                    AppStateHeader(
                        title = stringResource(Res.string.potd_thanks_voted),
                        description = stringResource(Res.string.potd_thanks_voted_desc),
                        icon = Icons.Rounded.CheckCircle,
                    )
                }

                state.isVotingActive && state.isCurrentUserHost -> {
                    AppStateHeader(
                        title = stringResource(Res.string.potd_running_title),
                        description = stringResource(Res.string.potd_running_desc),
                        icon = Icons.Rounded.EmojiEvents,
                    )
                    PrimaryButton(
                        text =
                        if (isEndLoading) {
                            stringResource(Res.string.potd_end_loading)
                        } else {
                            stringResource(Res.string.potd_end_now)
                        },
                        onClick = { isConfirmingEnd = true },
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
                    VerticalSpacerXXS()
                    Text(stringResource(Res.string.common_loading_check_vote_status))
                }

                !state.isCurrentUserSelectedParticipant -> {
                    AppStateHeader(
                        title = stringResource(Res.string.potd_not_eligible),
                        description = stringResource(Res.string.poll_not_eligible_desc),
                        icon = Icons.Rounded.EmojiEvents,
                    )
                }
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun PotdScreenStatusPreview() {
    AppPreview { PotdScreenContent(previewPotdState().toPotdScreenUiState(), {}) }
}

@ScreenPreviews
@Composable
private fun PotdScreenWaitingPreview() {
    AppPreview {
        PotdScreenContent(
            previewPotdState().copy(isVotingActive = false, isCurrentUserHost = false).toPotdScreenUiState(),
            {},
        )
    }
}

@ScreenPreviews
@Composable
private fun PotdScreenVotedPreview() {
    AppPreview { PotdScreenContent(previewPotdState().copy(hasUserVoted = true).toPotdScreenUiState(), {}) }
}
