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
            if (!state.isHostStatusResolved) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(8.dp))
                Text("Pruefe Host-Berechtigung...")
                return@Column
            }

            // --- ZUSTAND A: Wartezimmer / Inaktive Umfrage ---
            if (!state.isVotingActive) {
                Text("Warte auf den Host...", style = MaterialTheme.typography.headlineLarge)
                Text("Die Umfrage hat noch nicht begonnen oder ist bereits beendet.")

                Spacer(modifier = Modifier.height(24.dp))

                if (state.isCurrentUserHost) {
                    Text("Host-Modus aktiv", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))

                    if (isStartLoading) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    PrimaryButton(
                        modifier = Modifier.fillMaxWidth(),
                        text = "Als Host: Neue Runde starten (3 Min)",
                        enabled = !isStartLoading,
                        onClick = { viewModel.onEvent(PollEvent.StartPollAsHost) }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    PrimaryButton(
                        modifier = Modifier.fillMaxWidth(),
                        text = if (isResetLoading) "Loesche Bewertungen..." else "Als Host: Alle Bewertungen loeschen",
                        enabled = !isResetLoading,
                        onClick = { viewModel.onEvent(PollEvent.ResetAllRatingsAsHost) }
                    )
                }
            }

            // --- ZUSTAND B: Aktive Umfrage und User hat bereits abgestimmt ---
            else if (state.hasUserVoted) {
                Text(
                    "Vielen Dank!",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("Deine Bewertung wurde gespeichert.")
                Text("Warte auf die Ergebnisse der anderen...")
                Spacer(modifier = Modifier.height(24.dp))
                PrimaryButton(
                    modifier = Modifier.fillMaxWidth(),
                    text = "Ergebnisse ansehen",
                    onClick = onNavigateToSummaryScreen
                )
            }

            // --- ZUSTAND C: Host steuert laufende Runde ---
            else if (state.isCurrentUserHost) {
                Text(
                    text = "Host-Runde laeuft: ${state.timeLeftSeconds}s",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))

                if (isEndLoading) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                }

                PrimaryButton(
                    modifier = Modifier.fillMaxWidth(),
                    text = "Als Host: Umfrage jetzt beenden",
                    enabled = !isEndLoading,
                    onClick = { viewModel.onEvent(PollEvent.EndPollAsHost) }
                )
            }

            // --- ZUSTAND D: Teilnehmer wartet auf Vote-Statusauflosung ---
            else if (!state.isVoteStatusResolved) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(8.dp))
                Text("Pruefe deinen Abstimmungsstatus...")
            }
        }
    }
}
