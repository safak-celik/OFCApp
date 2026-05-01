package com.example.ofcapp.screens.survey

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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ofcapp.User.User
import com.example.ofcapp.components.RatingCard
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PollAction
import com.example.ofcapp.firebase.PollActionState
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurveyScreen(
    onBack: () -> Unit,
    onNavigateToPollScreen: () -> Unit,
    onNavigateToSummaryScreen: () -> Unit,
    viewModel: PollViewModel
) {
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }
    val isSubmitLoading = state.actionState is PollActionState.Loading &&
        state.actionState.action == PollAction.SUBMIT_RATINGS
    val isEndLoading = state.actionState is PollActionState.Loading &&
        state.actionState.action == PollAction.END_POLL
    val canSubmit = !isSubmitLoading && !state.hasUserVoted

    // Wenn die Umfrage beendet wird, zeige Dank-Screen statt zurück zu navigieren
    LaunchedEffect(state.isVotingActive) {
        if (!state.isVotingActive) {
            // Verzögere leicht, damit die UI Update verarbeiten kann
            return@LaunchedEffect
        }
    }

    // Teilnehmer mit bereits abgegebener Stimme gehen zurueck auf den Poll-Screen.
    // Host bleibt auf SurveyScreen und kann dort jederzeit beenden.
    LaunchedEffect(state.hasUserVoted, state.isVotingActive, state.isCurrentUserHost) {
        if (state.isVotingActive && state.hasUserVoted && !state.isCurrentUserHost) {
            onNavigateToPollScreen()
        }
    }

    val otherUsers = listOf(
        User(hostUser = true, name = "Yavsaki", rating = 0, numberOfRatings = 0, ratingMedian = 0.0f),
        User(hostUser = false, name = "Otis", rating = 0, numberOfRatings = 0, ratingMedian = 0.0f),
        User(hostUser = false, name = "King", rating = 0, numberOfRatings = 0, ratingMedian = 0.0f),
        User(hostUser = false, name = "Ameise", rating = 0, numberOfRatings = 0, ratingMedian = 0.0f),
        User(hostUser = false, name = "Randy", rating = 0, numberOfRatings = 0, ratingMedian = 0.0f),
        User(hostUser = false, name = "Espresso", rating = 0, numberOfRatings = 0, ratingMedian = 0.0f),
        User(hostUser = false, name = "Aybogen", rating = 0, numberOfRatings = 0, ratingMedian = 0.0f),
        User(hostUser = false, name = "KKK", rating = 0, numberOfRatings = 0, ratingMedian = 0.0f),
        User(hostUser = false, name = "Agent", rating = 0, numberOfRatings = 0, ratingMedian = 0.0f),
    )

    var currentRatings by remember { mutableStateOf(mapOf<String, Int>()) }

    LaunchedEffect(state.actionState) {
        when (val actionState = state.actionState) {
            is PollActionState.Success -> {
                when (actionState.action) {
                    PollAction.SUBMIT_RATINGS -> {
                        snackbarHostState.showSnackbar("Bewertungen gespeichert")
                        onNavigateToSummaryScreen()
                    }
                    PollAction.END_POLL -> {
                        snackbarHostState.showSnackbar("Umfrage beendet")
                        onNavigateToSummaryScreen()
                    }
                    else -> Unit
                }
                viewModel.onEvent(PollEvent.ConsumeActionState)
            }
            is PollActionState.Failure -> {
                if (actionState.action == PollAction.SUBMIT_RATINGS || actionState.action == PollAction.END_POLL) {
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
                title = { Text("Umfrage") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    if (state.isCurrentUserHost && state.isVotingActive) {
                        TextButton(
                            onClick = { viewModel.onEvent(PollEvent.EndPollAsHost) },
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
            // --- DANK-SCREEN: Umfrage beendet oder User hat abgestimmt ---
            if (!state.isVotingActive || (state.isVotingActive && state.hasUserVoted)) {
                Text(
                    "Vielen Dank für deine Bewertung!",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    "Deine Stimme wurde gezählt.",
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    if (state.isVotingActive) "Warte auf die Ergebnisse..." else "Die Abstimmung ist beendet.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(32.dp))
                PrimaryButton(
                    text = "Ergebnisse ansehen",
                    onClick = { onNavigateToSummaryScreen() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            // --- ABSTIMMUNGS-FORM: Umfrage läuft und User hat noch nicht abgestimmt ---
            else {
                val timerColor =
                    if (state.timeLeftSeconds <= 10) Color.Red else MaterialTheme.colorScheme.onBackground
                Text(
                    text = "Zeit übrig: ${state.timeLeftSeconds} Sekunden",
                    style = MaterialTheme.typography.headlineMedium,
                    color = timerColor,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = DimensionsImplementation.spacing.spacingS)
                ) {
                    items(otherUsers) { user ->
                        RatingCard(
                            user = user,
                            rating = currentRatings[user.name] ?: 0,
                            onRatingChange = { newRating ->
                                currentRatings = currentRatings + (user.name to newRating)
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (isSubmitLoading) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                }

                PrimaryButton(
                    onClick = { viewModel.onEvent(PollEvent.SubmitRatings(currentRatings)) },
                    enabled = canSubmit,
                    text = "Bewertungen absenden",
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                )
            }
        }
    }
}
