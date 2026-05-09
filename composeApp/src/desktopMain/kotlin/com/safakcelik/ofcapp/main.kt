package com.safakcelik.ofcapp

import android.app.Application
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.example.ofcapp.application.App
import com.example.ofcapp.di.appModule
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.FirebasePlatform
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import java.util.prefs.Preferences

fun main() {
    initializeFirebase()

    if (GlobalContext.getOrNull() == null) {
        startKoin {
            modules(appModule)
        }
    }

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "Clubs Team Rating",
        ) {
            App()
        }
    }
}

private fun initializeFirebase() {
    // Register Desktop FirebasePlatform implementation
    FirebasePlatform.initializeFirebasePlatform(object : FirebasePlatform() {
        private val prefs = Preferences.userRoot().node("ofcapp_firebase")

        override fun store(
            key: String,
            value: String,
        ) = prefs.put(key, value)
        override fun retrieve(key: String): String? = prefs.get(key, null)
        override fun clear(key: String) = prefs.remove(key)
        override fun log(msg: String) = println("[Firebase] $msg")
    })

    val ctx = Application()
    if (FirebaseApp.getApps(ctx).isNotEmpty()) return

    val options = FirebaseOptions.Builder()
        .setProjectId("ofcapp")
        .setApplicationId("1:1977106101:android:68899fe02615a1f5e608fc")
        .setApiKey("AIzaSyD9PQmp29w4gCriJoE66_c4yNgjeEczPbs")
        .setStorageBucket("ofcapp.firebasestorage.app")
        .setGcmSenderId("1977106101")
        .build()

    FirebaseApp.initializeApp(ctx, options)

    // Desktop: lokale SQLite-Cache-Persistenz deaktivieren, um Lock-/Init-Probleme zu vermeiden.
    FirebaseFirestore.getInstance().firestoreSettings =
        FirebaseFirestoreSettings.Builder()
            .setPersistenceEnabled(false)
            .build()
}
