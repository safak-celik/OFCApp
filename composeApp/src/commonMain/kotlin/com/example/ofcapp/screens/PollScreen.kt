package com.example.ofcapp.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PollAction
import com.example.ofcapp.firebase.PollActionState
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PollScreen(
    onBack: () -> Unit,
    onNavigateToSurveyScreen: () -> Unit,
    viewModel: PollViewModel,
) {
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }
    val isStartLoading = state.actionState is PollActionState.Loading &&
        state.actionState.action == PollAction.START_POLL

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

    LaunchedEffect(state.isVotingActive, state.hasUserVoted, state.isVoteStatusResolved) {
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

            // --- ZUSTAND A: Wartezimmer ---
            if (!state.isVotingActive) {
                Text("Warte auf den Host...", style = MaterialTheme.typography.headlineLarge)
                Text("Die Umfrage hat noch nicht begonnen oder ist bereits beendet.")

                Spacer(modifier = Modifier.height(32.dp))

                if (isStartLoading) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(16.dp))
                }

                PrimaryButton(
                    modifier = Modifier.fillMaxWidth(),
                    text = "Als Host: Umfrage starten (3 Min)",
                    enabled = !isStartLoading,
                    onClick = { viewModel.onEvent(PollEvent.StartPollAsHost) }
                )
            }

            // --- ZUSTAND B: Erfolgreich abgestimmt ---
            else if (state.hasUserVoted) {
                Text(
                    "Vielen Dank!",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Deine Bewertung wurde gespeichert.")
                Text("Warte auf die Ergebnisse der anderen...")
            } else if (!state.isVoteStatusResolved) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(8.dp))
                Text("Pruefe deinen Abstimmungsstatus...")
            }
        }
    }
}
