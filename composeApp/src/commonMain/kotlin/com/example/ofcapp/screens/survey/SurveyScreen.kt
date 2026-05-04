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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.RatingCard
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurveyScreen(
    onBack: () -> Unit,
    onNavigateToPollScreen: () -> Unit,
    onNavigateToSummaryScreen: () -> Unit,
    viewModel: SurveyScreenViewModel
) {
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onEvent(SurveyScreenEvent.ConsumeSnackbarMessage)
        }
    }

    LaunchedEffect(state.navigationTarget) {
        when (state.navigationTarget) {
            SurveyNavigationTarget.POLL_SCREEN -> {
                onNavigateToPollScreen()
                viewModel.onEvent(SurveyScreenEvent.ConsumeNavigationTarget)
            }

            SurveyNavigationTarget.SUMMARY_SCREEN -> {
                onNavigateToSummaryScreen()
                viewModel.onEvent(SurveyScreenEvent.ConsumeNavigationTarget)
            }

            null -> Unit
        }
    }

    Scaffold(
        containerColor = Color.White,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Umfrage") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    if (state.isCurrentUserHost && state.isVotingActive) {
                        TextButton(
                            onClick = { viewModel.onEvent(SurveyScreenEvent.EndPollAsHost) },
                            enabled = !state.isEndLoading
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
            if (state.navigationTarget == SurveyNavigationTarget.SUMMARY_SCREEN) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(12.dp))
                Text("Weiterleitung zu den Ergebnissen...")
                return@Column
            }

            // --- DANK-SCREEN: Umfrage beendet oder User hat abgestimmt ---
            if (state.shouldShowThankYouState) {
                SurveyThankYouScreen(
                    isVotingActive = state.isVotingActive,
                    timeLeftSeconds = state.timeLeftSeconds,
                    onNavigateToSummaryScreen = onNavigateToSummaryScreen
                )
            }
            else if (!state.isCurrentUserEligibleForCurrentPoll) {
                Text(
                    text = "Du bist für diese Umfrage nicht freigeschaltet.",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Nur die vom Host ausgewählten Nutzer dürfen an dieser Runde teilnehmen.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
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
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
                    contentPadding = PaddingValues(vertical = DimensionsImplementation.spacing.spacingS)
                ) {
                    items(state.users, key = { it.name }) { user ->
                        RatingCard(
                            user = user,
                            rating = state.currentRatings[user.name] ?: 0,
                            onRatingChange = { newRating ->
                                viewModel.onEvent(
                                    SurveyScreenEvent.OnRatingChanged(
                                        playerName = user.name,
                                        rating = newRating
                                    )
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (state.isSubmitLoading) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                }

                PrimaryButton(
                    onClick = { viewModel.onEvent(SurveyScreenEvent.SubmitRatings) },
                    enabled = state.canSubmit,
                    text = "Bewertungen absenden",
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                )
            }
        }
    }
}
