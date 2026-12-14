package com.safakcelik.ctrapp

import android.app.Application
import android.content.pm.ApplicationInfo
import com.example.ofcapp.core.data.network.installAppCheckTokenProvider
import com.example.ofcapp.demo.DemoTeam
import com.example.ofcapp.di.appModule
import com.google.firebase.appcheck.FirebaseAppCheck
import com.safakcelik.ctrapp.appcheck.FirebaseAppCheckTokenProvider
import com.safakcelik.ctrapp.appcheck.appCheckProviderFactory
import com.safakcelik.ctrapp.notifications.ensureAvailabilityNotificationChannel
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

class ClubsTeamRatingApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        DemoTeam.enabled = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        ensureAvailabilityNotificationChannel(this)
        // Before the first Firebase request: Firestore and Auth then attach App Check tokens on their own.
        FirebaseAppCheck.getInstance().installAppCheckProviderFactory(appCheckProviderFactory())
        installAppCheckTokenProvider(FirebaseAppCheckTokenProvider())

        // Koin darf pro Prozess nur einmal gestartet werden.
        if (GlobalContext.getOrNull() == null) {
            startKoin {
                androidContext(this@ClubsTeamRatingApplication)
                modules(appModule)
            }
        }
    }
}
