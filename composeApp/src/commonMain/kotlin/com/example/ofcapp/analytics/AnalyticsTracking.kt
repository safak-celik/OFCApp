package com.example.ofcapp.analytics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

@Composable
fun TrackScreenView(screen: AnalyticsScreen) {
    LaunchedEffect(screen) {
        AnalyticsManager.logScreen(screen.value)
    }
}
