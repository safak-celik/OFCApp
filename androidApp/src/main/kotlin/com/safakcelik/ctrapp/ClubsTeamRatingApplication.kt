package com.safakcelik.ctrapp

import android.app.Application
import android.content.pm.ApplicationInfo
import com.example.ofcapp.config.PersonalAccountsFeature
import com.example.ofcapp.demo.DemoTeam
import com.example.ofcapp.di.appModule
import com.safakcelik.ctrapp.notifications.ensureAvailabilityNotificationChannel
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

class ClubsTeamRatingApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val isDebuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        DemoTeam.enabled = isDebuggable
        PersonalAccountsFeature.enabled = isDebuggable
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
