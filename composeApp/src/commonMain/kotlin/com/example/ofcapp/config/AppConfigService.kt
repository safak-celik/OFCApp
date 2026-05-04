package com.example.ofcapp.config

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.remoteconfig.remoteConfig
import kotlin.time.Duration.Companion.hours

interface AppConfigService {
    suspend fun checkAppStatus(): Result<Boolean>
}

class FirebaseAppConfigService : AppConfigService {
    override suspend fun checkAppStatus(): Result<Boolean> = runCatching {
        val remoteConfig = Firebase.remoteConfig

        // Fail-open: Ohne Remote-Value bleibt die App aktiv.
        remoteConfig.setDefaults(APP_ACTIVE_KEY to true)

        remoteConfig.settings {
            minimumFetchInterval = REMOTE_CONFIG_FETCH_INTERVAL
        }

        remoteConfig.fetchAndActivate()

        remoteConfig.getValue(APP_ACTIVE_KEY).asBoolean()
    }

    private companion object {
        private const val APP_ACTIVE_KEY = "is_app_active"
        private val REMOTE_CONFIG_FETCH_INTERVAL = 3.hours
    }
}


