package com.example.ofcapp.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.screens.login.LoginEvent
import com.example.ofcapp.screens.login.LoginViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    playerName: String,
    onNavigateToPoll: () -> Unit,
    onNavigateToSummary: () -> Unit,
    onNavigateToOtisStats: () -> Unit,
    onLogout: () -> Unit,
    pollViewModel: PollViewModel,
    loginViewModel: LoginViewModel
) {
    val pollState = pollViewModel.state
    val coroutineScope = rememberCoroutineScope()

    val handleLogout = {
        coroutineScope.launch {
            // Trigger logout on the login viewmodel
            loginViewModel.onEvent(LoginEvent.Logout)
            // Small delay to ensure state and repository have updated
            kotlinx.coroutines.delay(200)
            // Then navigate
            onLogout()
        }
        Unit
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("OFC App") }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(DimensionsImplementation.spacing.spacingM),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Willkommen $playerName bei der OFC Player Rating App!",
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(bottom = DimensionsImplementation.spacing.spacingL)
                )

                PrimaryButton(
                    text = if (pollState.isCurrentUserHost && !pollState.isVotingActive) " Umfrage starten" else "An einer Umfrage teilnehmen",
                    onClick = onNavigateToPoll,
                    enabled = pollState.isCurrentUserHost || pollState.isVotingActive,
                    modifier = Modifier.fillMaxWidth()
                )

                PrimaryButton(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = DimensionsImplementation.spacing.spacingS),
                    text = "Ergebnisse ansehen",
                    onClick = onNavigateToSummary
                )
                PrimaryButton(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = DimensionsImplementation.spacing.spacingS),
                    text = "Otis Pro Club Statistiken",
                    onClick = onNavigateToOtisStats
                )
            }

            SecondaryButton(
                modifier = Modifier
                    .fillMaxWidth(),
                text = "Abmelden",
                onClick = handleLogout,
                enabled = true
            )
        }
    }
}
