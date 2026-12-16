package com.example.clubsrating

import androidx.compose.ui.window.ComposeUIViewController
import com.example.clubsrating.application.App
import com.example.clubsrating.auth.AppleTokenRevokeBridge
import com.example.clubsrating.auth.NativeSignInBridge
import com.example.clubsrating.auth.asLauncher
import com.example.clubsrating.auth.asRevoker
import com.example.clubsrating.core.AppCheckTokenBridge
import com.example.clubsrating.core.asProvider
import com.example.clubsrating.core.data.network.installAppCheckTokenProvider
import com.example.clubsrating.demo.DemoTeam
import com.example.clubsrating.di.appModule
import com.example.clubsrating.feature.account.domain.ProviderSignInLaunchers
import org.koin.core.context.startKoin
import platform.UIKit.UIViewController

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

fun mainViewController(
    debug: Boolean,
    appleSignIn: NativeSignInBridge?,
    googleSignIn: NativeSignInBridge?,
    appleTokenRevoke: AppleTokenRevokeBridge?,
    appCheck: AppCheckTokenBridge?,
): UIViewController {
    DemoTeam.enabled = debug
    appCheck?.let { installAppCheckTokenProvider(it.asProvider()) }
    val signInProviders = ProviderSignInLaunchers(
        google = googleSignIn?.asLauncher(),
        apple = appleSignIn?.asLauncher(),
        appleTokenRevoker = appleTokenRevoke?.asRevoker(),
    )
    return ComposeUIViewController {
        // Ensure Koin is initialized before rendering
        @Suppress("UNUSED_VARIABLE")
        val koinReady = koinInitialized
        App(signInProviders = signInProviders)
    }
}
