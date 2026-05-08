package com.safakcelik.ofcapp

import android.app.Application
import com.example.ofcapp.di.appModule
import com.safakcelik.ofcapp.notifications.ensureAvailabilityNotificationChannel
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

class ClubsTeamRatingApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        ensureAvailabilityNotificationChannel(this)

        // Koin darf pro Prozess nur einmal gestartet werden.
        if (GlobalContext.getOrNull() == null) {
            startKoin {
                androidContext(this@ClubsTeamRatingApplication)
                modules(appModule)
            }
        }
    }
}
