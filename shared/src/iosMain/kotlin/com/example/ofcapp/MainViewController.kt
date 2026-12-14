package com.example.ofcapp

import androidx.compose.ui.window.ComposeUIViewController
import com.example.ofcapp.application.App
import com.example.ofcapp.auth.AppleTokenRevokeBridge
import com.example.ofcapp.auth.NativeSignInBridge
import com.example.ofcapp.auth.asLauncher
import com.example.ofcapp.auth.asRevoker
import com.example.ofcapp.core.AppCheckTokenBridge
import com.example.ofcapp.core.asProvider
import com.example.ofcapp.core.data.network.installAppCheckTokenProvider
import com.example.ofcapp.demo.DemoTeam
import com.example.ofcapp.di.appModule
import com.example.ofcapp.feature.account.domain.ProviderSignInLaunchers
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
