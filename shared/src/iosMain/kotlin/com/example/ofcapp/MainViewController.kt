package com.example.ofcapp

import androidx.compose.ui.window.ComposeUIViewController
import com.example.ofcapp.application.App
import com.example.ofcapp.demo.DemoTeam
import com.example.ofcapp.di.appModule
import org.koin.core.context.startKoin

// Guarantee Koin initialization before any Composables are rendered
private val koinInitialized: Boolean =
    run {
        try {
            startKoin {
                modules(appModule)
            }
            true
        } catch (e: Exception) {
            // Koin already started, that's fine
            true
        }
    }

fun mainViewController(debug: Boolean) = ComposeUIViewController {
    DemoTeam.enabled = debug
    // Ensure Koin is initialized before rendering
    @Suppress("UNUSED_VARIABLE")
    val koinReady = koinInitialized
    App()
}
