package com.example.ofcapp.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ofcapp.User.User
import com.example.ofcapp.components.RatingCard
import com.example.ofcapp.components.StarRatingBar
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PollScreen(
    onBack: () -> Unit,
    onNavigateToSurveyScreen: () -> Unit,
) {
    val viewModel = viewModel { PollViewModel() }
    val state = viewModel.state
    Scaffold(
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

                PrimaryButton(
                    modifier = Modifier.fillMaxWidth(),
                    text = "Als Host: Umfrage starten (3 Min)",
                    onClick = {
                        viewModel.onEvent(PollEvent.StartPollAsHost)
                        onNavigateToSurveyScreen()
                    })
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
            } else {
                onNavigateToSurveyScreen()
            }
        }
    }
}
