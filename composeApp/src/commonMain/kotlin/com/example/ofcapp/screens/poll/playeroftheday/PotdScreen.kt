package com.example.ofcapp.screens.poll.playeroftheday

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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PotdAction
import com.example.ofcapp.firebase.PotdActionState
import com.example.ofcapp.firebase.PotdEvent
import com.example.ofcapp.firebase.PotdViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PotdScreen(
    onBack: () -> Unit,
    onNavigateToParticipantSelection: () -> Unit,
    onNavigateToVoteScreen: () -> Unit,
    onNavigateToSummaryScreen: () -> Unit,
    viewModel: PotdViewModel
) {
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }

    val isEndLoading = state.actionState is PotdActionState.Loading &&
        state.actionState.action == PotdAction.END_POTD

    LaunchedEffect(state.actionState) {
        when (val actionState = state.actionState) {
            is PotdActionState.Success -> {
                when (actionState.action) {
                    PotdAction.SUBMIT_VOTE -> snackbarHostState.showSnackbar("Deine Stimme wurde gespeichert.")
                    PotdAction.END_POTD -> snackbarHostState.showSnackbar("Player-of-the-Day-Umfrage beendet.")
                    else -> Unit
                }
                viewModel.onEvent(PotdEvent.ConsumeActionState)
            }

            is PotdActionState.Failure -> {
                snackbarHostState.showSnackbar(actionState.message)
                viewModel.onEvent(PotdEvent.ConsumeActionState)
            }

            else -> Unit
        }
    }

    LaunchedEffect(
        state.isVotingActive,
        state.isVoteStatusResolved,
        state.hasUserVoted,
        state.isCurrentUserSelectedParticipant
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

    Scaffold(
        containerColor = Color.White,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                ),
                title = { Text("Player of the Day") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    if (state.isCurrentUserHost && state.isVotingActive) {
                        TextButton(
                            onClick = { viewModel.onEvent(PotdEvent.EndPotdAsHost) },
                            enabled = !isEndLoading
                        ) {
                            Text("Beenden")
                        }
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
                    Text(
                        text = "Starte eine neue Runde für den Player of the Day.",
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Teilnehmer ausgewählt: ${state.selectedParticipants.size}/${state.availableParticipants.size}",
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    PrimaryButton(
                        text = "Teilnehmer wählen & starten",
                        onClick = onNavigateToParticipantSelection,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                state.hasUserVoted -> {
                    Text(
                        text = "Danke! Deine Stimme wurde abgegeben.",
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Zeit übrig: ${state.timeLeftSeconds} Sekunden")
                    Spacer(modifier = Modifier.height(16.dp))
                }

                state.isVotingActive && state.isCurrentUserHost -> {
                    Text(
                        text = "POTD-Runde läuft",
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Zeit übrig: ${state.timeLeftSeconds} Sekunden")
                    Spacer(modifier = Modifier.height(16.dp))
                    PrimaryButton(
                        text = if (isEndLoading) "Beende..." else "Runde jetzt beenden",
                        onClick = { viewModel.onEvent(PotdEvent.EndPotdAsHost) },
                        enabled = !isEndLoading
                    )
                }

                !state.isVotingActive -> {
                    Text(
                        text = "Warte auf den Host...",
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Die Player-of-the-Day-Umfrage wurde noch nicht gestartet.",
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
                        "Du bist für diese Runde nicht freigeschaltet.",
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}



