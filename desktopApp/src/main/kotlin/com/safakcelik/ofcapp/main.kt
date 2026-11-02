package com.safakcelik.ctrapp

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.example.ofcapp.application.App
import com.example.ofcapp.di.appModule
import com.safakcelik.ofcapp.initializeDesktopFirebase
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

fun main() {
    initializeDesktopFirebase()

    if (GlobalContext.getOrNull() == null) {
        startKoin {
            modules(appModule)
        }
    }

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Clubs Rating",
        ) {
            App()
        }
    }
}
