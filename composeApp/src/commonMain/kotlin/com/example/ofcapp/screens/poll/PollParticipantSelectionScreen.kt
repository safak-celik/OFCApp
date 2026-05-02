package com.example.ofcapp.screens.poll

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PollAction
import com.example.ofcapp.firebase.PollActionState
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PollParticipantSelectionScreen(
    onBack: () -> Unit,
    onPollStarted: () -> Unit,
    viewModel: PollViewModel
) {
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }
    val isStartLoading = state.actionState is PollActionState.Loading &&
        state.actionState.action == PollAction.START_POLL

    LaunchedEffect(state.actionState) {
        when (val actionState = state.actionState) {
            is PollActionState.Success -> {
                if (actionState.action == PollAction.START_POLL) {
                    snackbarHostState.showSnackbar("Umfrage gestartet")
                    viewModel.onEvent(PollEvent.ConsumeActionState)
                    onPollStarted()
                }
            }
            is PollActionState.Failure -> {
                if (actionState.action == PollAction.START_POLL) {
                    snackbarHostState.showSnackbar(actionState.message)
                    viewModel.onEvent(PollEvent.ConsumeActionState)
                }
            }
            else -> Unit
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Teilnehmer auswählen") },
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
                    horizontal = DimensionsImplementation.spacing.spacingS,
                    vertical = DimensionsImplementation.spacing.spacingM
                )
        ) {
            Text(
                text = "Wähle vor dem Start aus, welche Nutzer an dieser Umfrage teilnehmen dürfen.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Auswahl: ${state.selectedParticipants.size}/${state.availableParticipants.size}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Row {
                    Text(
                        text = "Alle",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .clickable { viewModel.onEvent(PollEvent.SelectAllParticipants) }
                            .padding(8.dp)
                    )
                    Text(
                        text = "Keine",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .clickable { viewModel.onEvent(PollEvent.ClearParticipantSelection) }
                            .padding(8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(state.availableParticipants, key = { it }) { playerName ->
                    val isSelected = playerName in state.selectedParticipants
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.onEvent(PollEvent.ToggleParticipantSelection(playerName))
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = playerName,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = {
                                viewModel.onEvent(PollEvent.ToggleParticipantSelection(playerName))
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            PrimaryButton(
                text = if (isStartLoading) "Starte Umfrage..." else "Umfrage mit Auswahl starten",
                onClick = { viewModel.onEvent(PollEvent.StartPollAsHost) },
                enabled = !isStartLoading && state.selectedParticipants.isNotEmpty(),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

