package com.example.ofcapp.screens.poll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment

@Composable
fun PollWaitingForHostScreen() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Warte auf den Host...", style = MaterialTheme.typography.headlineLarge)
        Text("Die Umfrage hat noch nicht begonnen oder ist bereits beendet.")
    }
}

