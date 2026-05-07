package com.example.ofcapp.screens.poll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PollAction
import com.example.ofcapp.firebase.PollActionState
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollViewModel
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.common_loading_check_host
import ofcapp.composeapp.generated.resources.common_loading_check_vote_status
import ofcapp.composeapp.generated.resources.poll_not_eligible_desc
import ofcapp.composeapp.generated.resources.poll_not_eligible_title
import ofcapp.composeapp.generated.resources.poll_snackbar_ended
import ofcapp.composeapp.generated.resources.poll_snackbar_reset
import ofcapp.composeapp.generated.resources.poll_snackbar_saved
import ofcapp.composeapp.generated.resources.poll_title
import ofcapp.composeapp.generated.resources.poll_wait_host_desc
import ofcapp.composeapp.generated.resources.poll_wait_host_title
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PollScreen(
    onBack: () -> Unit,
    onNavigateToParticipantSelection: () -> Unit,
    onNavigateToSurveyScreen: () -> Unit,
    viewModel: PollViewModel,
) {
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(Res.string.poll_snackbar_saved)
    val endedMessage = stringResource(Res.string.poll_snackbar_ended)
    val resetMessage = stringResource(Res.string.poll_snackbar_reset)

    val isEndLoading =
        state.actionState is PollActionState.Loading &&
                state.actionState.action == PollAction.END_POLL
    val isResetLoading =
        state.actionState is PollActionState.Loading &&
                state.actionState.action == PollAction.RESET_RATINGS

    LaunchedEffect(state.actionState) {
        when (val actionState = state.actionState) {
            is PollActionState.Success -> {
                when (actionState.action) {
                    PollAction.SUBMIT_RATINGS -> {
                        snackbarHostState.showSnackbar(savedMessage)
                    }

                    PollAction.END_POLL -> {
                        snackbarHostState.showSnackbar(endedMessage)
                    }

                    PollAction.RESET_RATINGS -> {
                        snackbarHostState.showSnackbar(resetMessage)
                    }

                    else -> Unit
                }
                viewModel.onEvent(PollEvent.ConsumeActionState)
            }

            is PollActionState.Failure -> {
                snackbarHostState.showSnackbar(actionState.message)
                viewModel.onEvent(PollEvent.ConsumeActionState)
            }

            else -> Unit
        }
    }

    // Alle Nutzer (inkl. Host) gehen bei aktiver Runde zur Abstimmung, wenn sie noch nicht abgestimmt haben.
    LaunchedEffect(
        state.isVotingActive,
        state.isVoteStatusResolved,
        state.hasUserVoted,
        state.isCurrentUserHost,
        state.isCurrentUserSelectedParticipant,
    ) {
        if (
            state.isVotingActive &&
            state.isVoteStatusResolved &&
            !state.hasUserVoted &&
            state.isCurrentUserSelectedParticipant
        ) {
            onNavigateToSurveyScreen()
        }
    }

    Scaffold(
        containerColor = Color.White,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
                title = { Text(stringResource(Res.string.poll_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(
                        vertical = DimensionsImplementation.spacing.spacingM,
                        horizontal = DimensionsImplementation.spacing.spacingS,
                    ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            when {
                !state.isHostStatusResolved -> {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                    Text(stringResource(Res.string.common_loading_check_host))
                }

                !state.isVotingActive && state.isCurrentUserHost -> {
                    PollHostControlScreen(
                        isResetLoading = isResetLoading,
                        onOpenParticipantSelection = onNavigateToParticipantSelection,
                        onResetRatings = { viewModel.onEvent(PollEvent.ResetAllRatingsAsHost) },
                    )
                }

                state.hasUserVoted -> {
                    PollVoteSubmittedWaitingScreen(
                        time = state.timeLeftSeconds,
                        isHostUser = state.isCurrentUserHost,
                        onCancelVoting = {},
                        onNavigationToSummaryClick = { onNavigateToSurveyScreen() },
                    )
                }

                !state.isVotingActive -> {
                    Text(
                        stringResource(Res.string.poll_wait_host_title),
                        style = MaterialTheme.typography.headlineLarge,
                    )
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                    Text(
                        stringResource(Res.string.poll_wait_host_desc),
                        textAlign = TextAlign.Center,
                    )
                }

                !state.isVoteStatusResolved -> {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                    Text(stringResource(Res.string.common_loading_check_vote_status))
                }

                !state.isCurrentUserSelectedParticipant -> {
                    Text(
                        stringResource(Res.string.poll_not_eligible_title),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                    Text(stringResource(Res.string.poll_not_eligible_desc))
                }
            }
        }
    }
}

@Preview
@Composable
private fun PollVoteSubmittedWaitingScreenPreView() {
    Surface {
        PollVoteSubmittedWaitingScreen(
            isHostUser = true,
            time = 100,
            onCancelVoting = {},
            onNavigationToSummaryClick = {},
        )
    }
}


@Preview
@Composable
private fun PollHostControlScreenPreview() {
    Surface {
        PollHostControlScreen(
            isResetLoading = false,
            onOpenParticipantSelection = {},
            onResetRatings = {},
        )
    }
}
