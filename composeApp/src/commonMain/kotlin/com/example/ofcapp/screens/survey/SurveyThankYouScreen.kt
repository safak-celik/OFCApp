package com.example.ofcapp.screens.survey

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.buttons.PrimaryButton

@Composable
fun SurveyThankYouScreen(
    isVotingActive: Boolean,
    timeLeftSeconds: Int,
    onNavigateToSummaryScreen: () -> Unit
) {
    Text(
        "Vielen Dank fuer deine Bewertung!",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )
    Spacer(modifier = Modifier.height(16.dp))

    Text(
        "Deine Stimme wurde gezaehlt.",
        style = MaterialTheme.typography.bodyLarge
    )
    Spacer(modifier = Modifier.height(8.dp))

    if (isVotingActive) {
        Text(
            text = "Zeit bis zum Voting-Ende: ${timeLeftSeconds.coerceAtLeast(0)} Sekunden",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(6.dp))
    }

    Text(
        if (isVotingActive) "Warte auf die Ergebnisse..." else "Die Abstimmung ist beendet.",
        style = MaterialTheme.typography.bodyMedium
    )

    Spacer(modifier = Modifier.height(32.dp))
    PrimaryButton(
        text = "Ergebnisse ansehen",
        onClick = onNavigateToSummaryScreen,
        modifier = Modifier.fillMaxWidth()
    )
}

