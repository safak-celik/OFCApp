package com.example.ofcapp.screens.poll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.buttons.PrimaryButton

@Composable
fun PollVoteSubmittedWaitingScreen(
    onNavigateToSummaryScreen: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "Abstimmung erfolgreich abgeschickt",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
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
}

