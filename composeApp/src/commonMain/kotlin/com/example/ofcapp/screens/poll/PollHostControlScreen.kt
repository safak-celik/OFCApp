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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.buttons.PrimaryButton

@Composable
fun PollHostControlScreen(
    selectedParticipantsCount: Int,
    totalParticipantsCount: Int,
    isResetLoading: Boolean,
    onOpenParticipantSelection: () -> Unit,
    onResetRatings: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Warte auf den Host...", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Die Umfrage hat noch nicht begonnen oder ist bereits beendet.",
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))
        Text("Host-Modus aktiv", style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(8.dp))

        PrimaryButton(
            modifier = Modifier.fillMaxWidth(),
            text = "Teilnehmer wählen & Runde starten",
            onClick = onOpenParticipantSelection
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Ausgewählt: $selectedParticipantsCount von $totalParticipantsCount Nutzern",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(8.dp))

        PrimaryButton(
            modifier = Modifier.fillMaxWidth(),
            text = if (isResetLoading) "Lösche Bewertungen..." else "Als Host: Alle Bewertungen löschen",
            enabled = false,// TODO for now disabled //!isResetLoading,
            onClick = onResetRatings
        )
    }
}

