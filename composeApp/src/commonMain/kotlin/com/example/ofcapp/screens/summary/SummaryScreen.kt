package com.example.ofcapp.screens.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import com.example.ofcapp.components.PlayerSummaryBar
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PollAction
import com.example.ofcapp.firebase.PollActionState
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreen(
    onBack: () -> Unit,
    onNavigateToPlayerDetails: (String) -> Unit,
    viewModel: PollViewModel
) {
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }
    val isLoadingSummary = state.actionState is PollActionState.Loading &&
        state.actionState.action == PollAction.LOAD_SUMMARY
    val pullToRefreshState = rememberPullToRefreshState()

    LaunchedEffect(Unit) {
        viewModel.onEvent(PollEvent.LoadSummary)
    }

    LaunchedEffect(state.actionState) {
        when (val actionState = state.actionState) {
            is PollActionState.Failure -> {
                if (actionState.action == PollAction.LOAD_SUMMARY) {
                    snackbarHostState.showSnackbar(actionState.message)
                    viewModel.onEvent(PollEvent.ConsumeActionState)
                }
            }
            is PollActionState.Success -> {
                if (actionState.action == PollAction.LOAD_SUMMARY) {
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
                title = { Text("Auswertung") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        PullToRefreshBox(
            state = pullToRefreshState,
            isRefreshing = isLoadingSummary,
            onRefresh = { viewModel.onEvent(PollEvent.LoadSummary) },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        vertical = DimensionsImplementation.spacing.spacingM,
                        horizontal = DimensionsImplementation.spacing.spacingS
                    )
            ) {
                Text(
                    text = "Bewertungsübersicht",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Du siehst, wie oft jeder Spieler bewertet wurde und welchen Durchschnitt er aktuell hat.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(24.dp))

                when {
                    isLoadingSummary && state.summaryEntries.isEmpty() -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CircularProgressIndicator()
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Lade Auswertung...")
                        }
                    }

                    state.summaryEntries.isEmpty() -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Noch keine Bewertungen vorhanden.",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Sobald Stimmen abgegeben wurden, erscheinen hier die Ergebnisse.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            PrimaryButton(
                                text = "Erneut laden",
                                onClick = { viewModel.onEvent(PollEvent.LoadSummary) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(vertical = DimensionsImplementation.spacing.spacingS),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(
                                items = state.summaryEntries,
                                key = { summaryEntry -> summaryEntry.playerName }
                            ) { summaryEntry ->
                                PlayerSummaryBar(
                                    summary = summaryEntry,
                                    onClick = { onNavigateToPlayerDetails(summaryEntry.playerName) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}





