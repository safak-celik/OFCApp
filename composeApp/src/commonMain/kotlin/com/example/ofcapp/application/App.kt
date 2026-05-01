package com.example.ofcapp.application

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollViewModel

@Composable
fun App() {
    MaterialTheme {
        // 1. Wir lesen den State direkt aus deinem BaseViewModel aus.
        // Da du intern 'mutableStateOf' nutzt, reagiert Compose hier automatisch auf Änderungen!
        val viewModel = viewModel { PollViewModel() }
        val state = viewModel.state

        // 2. Dummy-Daten für die anderen Nutzer (Später lädst du die aus Firestore)
        val otherUsers = listOf("Nutzer A", "Nutzer B", "Nutzer C")

        // 3. Ein lokaler Speicher für die aktuell ausgewählten Sterne
        var currentRatings by remember { mutableStateOf(mapOf<String, Int>()) }

        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            // --- ZUSTAND A: Wartezimmer ---
            if (!state.isVotingActive) {
                Text("Warte auf den Host...", style = MaterialTheme.typography.headlineLarge)
                Text("Die Umfrage hat noch nicht begonnen oder ist bereits beendet.")

                Spacer(modifier = Modifier.height(32.dp))

                // Button, der ein MVI-Event feuert
                Button(onClick = { viewModel.onEvent(PollEvent.StartPollAsHost) }) {
                    Text("Als Host: Umfrage starten (3 Min)")
                }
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
            }

            // --- ZUSTAND C: Aktiv am Abstimmen ---
            else {
                // Der Timer (rot, wenn unter 10 Sekunden)
                val timerColor =
                    if (state.timeLeftSeconds <= 10) Color.Red else MaterialTheme.colorScheme.onBackground
                Text(
                    text = "Zeit übrig: ${state.timeLeftSeconds} Sekunden",
                    style = MaterialTheme.typography.headlineMedium,
                    color = timerColor,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Die Liste der Nutzer
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(otherUsers) { userName ->
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            elevation = CardDefaults.cardElevation(4.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(userName, style = MaterialTheme.typography.headlineMedium)
                                Spacer(modifier = Modifier.height(8.dp))

                                // Die Sterne-Komponente
                                StarRatingBar(
                                    rating = currentRatings[userName] ?: 0,
                                    onRatingChanged = { newRating ->
                                        currentRatings =
                                            currentRatings + (userName to newRating)
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Der Absenden-Button (feuert ebenfalls ein Event)
                PrimaryButton(
                    onClick = { viewModel.onEvent(PollEvent.SubmitRatings(currentRatings)) },
                    text = "Bewertungen absenden",
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                )
            }
        }
    }
}


// --- Hilfskomponente für die Sterne ---
@Composable
fun StarRatingBar(
    rating: Int,
    onRatingChanged: (Int) -> Unit
) {
    Row {
        for (i in 1..5) {
            val isSelected = i <= rating
            Icon(
                imageVector = if (isSelected) Icons.Filled.Star else Icons.Outlined.Star,
                contentDescription = "$i Sterne",
                tint = if (isSelected) Color(0xFFFFD700) else Color.Gray, // Gold oder Grau
                modifier = Modifier
                    .size(40.dp)
                    .padding(4.dp)
                    .clickable { onRatingChanged(i) }
            )
        }
    }
}