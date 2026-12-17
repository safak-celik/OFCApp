package com.safakcelik.clubsrating

import android.app.Application
import android.content.pm.ApplicationInfo
import com.example.clubsrating.core.data.network.installAppCheckTokenProvider
import com.example.clubsrating.demo.DemoTeam
import com.example.clubsrating.di.appModule
import com.google.firebase.appcheck.FirebaseAppCheck
import com.safakcelik.clubsrating.appcheck.FirebaseAppCheckTokenProvider
import com.safakcelik.clubsrating.appcheck.appCheckProviderFactory
import com.safakcelik.clubsrating.environment.configureEnvironment
import com.safakcelik.clubsrating.notifications.ensureNotificationChannels
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

class ClubsTeamRatingApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        configureEnvironment()
        DemoTeam.enabled = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        ensureNotificationChannels(this)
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
