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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PollAction
import com.example.ofcapp.firebase.PollActionState
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.screens.poll.PollHostControlScreen
import com.example.ofcapp.screens.poll.PollHostRunningScreen
import com.example.ofcapp.screens.poll.PollVoteSubmittedWaitingScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PollScreen(
    onBack: () -> Unit,
    onNavigateToParticipantSelection: () -> Unit,
    onNavigateToSurveyScreen: () -> Unit,
    onNavigateToSummaryScreen: () -> Unit,
    viewModel: PollViewModel,
) {
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }

    val isEndLoading = state.actionState is PollActionState.Loading &&
            state.actionState.action == PollAction.END_POLL
    val isResetLoading = state.actionState is PollActionState.Loading &&
            state.actionState.action == PollAction.RESET_RATINGS

    LaunchedEffect(state.actionState) {
        when (val actionState = state.actionState) {
            is PollActionState.Success -> {
                when (actionState.action) {
                    PollAction.SUBMIT_RATINGS -> {
                        snackbarHostState.showSnackbar("Bewertung erfolgreich gespeichert")
                    }

                    PollAction.END_POLL -> {
                        snackbarHostState.showSnackbar("Umfrage beendet")
                    }

                    PollAction.RESET_RATINGS -> {
                        snackbarHostState.showSnackbar("Alle Bewertungen wurden gelöscht")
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
        state.isCurrentUserSelectedParticipant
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                ),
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
            when {
                !state.isHostStatusResolved -> {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Prüfe Host-Berechtigung...")
                }

                !state.isVotingActive && state.isCurrentUserHost -> {
                    PollHostControlScreen(
                        selectedParticipantsCount = state.selectedParticipants.size,
                        totalParticipantsCount = state.availableParticipants.size,
                        isResetLoading = isResetLoading,
                        onOpenParticipantSelection = onNavigateToParticipantSelection,
                        onResetRatings = { viewModel.onEvent(PollEvent.ResetAllRatingsAsHost) }
                    )
                }

                state.hasUserVoted -> {
                    PollVoteSubmittedWaitingScreen(
                        onNavigateToSummaryScreen = onNavigateToSummaryScreen
                    )
                }

                state.isVotingActive && state.isCurrentUserHost -> {
                    PollHostRunningScreen(
                        timeLeftSeconds = state.timeLeftSeconds,
                        isEndLoading = isEndLoading,
                        onEndPoll = { viewModel.onEvent(PollEvent.EndPollAsHost) }
                    )
                }

                !state.isVotingActive -> {
                    Text(
                        "Warte auf den Host...",
                        style = androidx.compose.material3.MaterialTheme.typography.headlineLarge
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Die Umfrage hat noch nicht begonnen oder ist bereits beendet.",
                        textAlign = TextAlign.Center
                    )
                }

                !state.isVoteStatusResolved -> {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Prüfe deinen Abstimmungsstatus...")
                }

                !state.isCurrentUserSelectedParticipant -> {
                    Text(
                        "Du bist für diese Umfrage nicht freigeschaltet.",
                        style = androidx.compose.material3.MaterialTheme.typography.headlineSmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Nur die vom Host ausgewählten Nutzer können an dieser Runde teilnehmen.")
                }
            }
        }
    }
}
