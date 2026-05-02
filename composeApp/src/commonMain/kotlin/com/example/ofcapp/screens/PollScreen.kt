package com.example.ofcapp.screens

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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PollAction
import com.example.ofcapp.firebase.PollActionState
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollUiStage
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.screens.poll.PollHostControlScreen
import com.example.ofcapp.screens.poll.PollHostRunningScreen
import com.example.ofcapp.screens.poll.PollVoteStatusLoadingScreen
import com.example.ofcapp.screens.poll.PollVoteSubmittedWaitingScreen
import com.example.ofcapp.screens.poll.PollWaitingForHostScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PollScreen(
    onBack: () -> Unit,
    onNavigateToSurveyScreen: () -> Unit,
    onNavigateToSummaryScreen: () -> Unit,
    viewModel: PollViewModel,
) {
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }

    val isStartLoading = state.actionState is PollActionState.Loading &&
        state.actionState.action == PollAction.START_POLL
    val isEndLoading = state.actionState is PollActionState.Loading &&
        state.actionState.action == PollAction.END_POLL
    val isResetLoading = state.actionState is PollActionState.Loading &&
        state.actionState.action == PollAction.RESET_RATINGS

    LaunchedEffect(state.actionState) {
        when (val actionState = state.actionState) {
            is PollActionState.Success -> {
                when (actionState.action) {
                    PollAction.START_POLL -> {
                        snackbarHostState.showSnackbar("Umfrage gestartet")
                        onNavigateToSurveyScreen()
                    }
                    PollAction.SUBMIT_RATINGS -> {
                        snackbarHostState.showSnackbar("Bewertung erfolgreich gespeichert")
                    }
                    PollAction.END_POLL -> {
                        snackbarHostState.showSnackbar("Umfrage beendet")
                    }
                    PollAction.RESET_RATINGS -> {
                        snackbarHostState.showSnackbar("Alle Bewertungen wurden geloescht")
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
    LaunchedEffect(state.isVotingActive, state.isVoteStatusResolved, state.hasUserVoted) {
        if (state.isVotingActive && state.isVoteStatusResolved && !state.hasUserVoted) {
            onNavigateToSurveyScreen()
        }
    }


    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Umfrage") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(
                    vertical = DimensionsImplementation.spacing.spacingM,
                    horizontal = DimensionsImplementation.spacing.spacingS
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            when (state.uiStage) {
                PollUiStage.HOST_PERMISSION_LOADING -> {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Pruefe Host-Berechtigung...")
                }

                PollUiStage.HOST_IDLE_CONTROL -> {
                    PollHostControlScreen(
                        isStartLoading = isStartLoading,
                        isResetLoading = isResetLoading,
                        onStartPoll = { viewModel.onEvent(PollEvent.StartPollAsHost) },
                        onResetRatings = { viewModel.onEvent(PollEvent.ResetAllRatingsAsHost) }
                    )
                }

                PollUiStage.USER_IDLE_WAITING -> {
                    PollWaitingForHostScreen()
                }

                PollUiStage.VOTE_SUBMITTED_WAITING -> {
                    PollVoteSubmittedWaitingScreen(
                        onNavigateToSummaryScreen = onNavigateToSummaryScreen
                    )
                }

                PollUiStage.HOST_ACTIVE_CONTROL -> {
                    PollHostRunningScreen(
                        timeLeftSeconds = state.timeLeftSeconds,
                        isEndLoading = isEndLoading,
                        onEndPoll = { viewModel.onEvent(PollEvent.EndPollAsHost) }
                    )
                }

                PollUiStage.USER_VOTE_STATUS_LOADING -> {
                    PollVoteStatusLoadingScreen()
                }
            }
        }
    }
}
