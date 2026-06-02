package com.example.ofcapp.config

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.remoteconfig.remoteConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.time.Duration.Companion.minutes

interface AppConfigService {
    suspend fun checkAppStatus(clubKey: String): Result<Boolean>
}

class FirebaseAppConfigService : AppConfigService {
    override suspend fun checkAppStatus(clubKey: String): Result<Boolean> = runCatching {
        val remoteConfig = Firebase.remoteConfig

        // Fail-open: Ohne Remote-Values bleibt die App aktiv und keine Mannschaft ist gesperrt.
        remoteConfig.setDefaults(
            APP_ACTIVE_KEY to true,
            BLOCKED_CLUBS_JSON_KEY to "{\"blocked\":[]}",
        )

        remoteConfig.settings {
            minimumFetchInterval = REMOTE_CONFIG_FETCH_INTERVAL
        }

        remoteConfig.fetchAndActivate()

        val isGloballyActive = remoteConfig.getValue(APP_ACTIVE_KEY).asBoolean()
        if (!isGloballyActive) return@runCatching false

        val blockedClubKeys =
            parseBlockedClubKeys(
                remoteConfig
                    .getValue(BLOCKED_CLUBS_JSON_KEY)
                    .asString(),
            )

        val normalizedClubKey = clubKey.trim().lowercase()
        normalizedClubKey !in blockedClubKeys
    }

    private companion object {
        private const val APP_ACTIVE_KEY = "is_app_active"
        private const val BLOCKED_CLUBS_JSON_KEY = "blocked_clubs_json"
        private val REMOTE_CONFIG_FETCH_INTERVAL = 30.minutes

        private val configJson = Json { ignoreUnknownKeys = true }
    }

    private fun parseBlockedClubKeys(rawConfig: String): Set<String> {
        val normalizedRaw = rawConfig.trim()
        if (normalizedRaw.isEmpty()) return emptySet()

        // Primärformat: {"blocked":["club_a","club_b"]}
        val fromJson =
            runCatching {
                configJson
                    .parseToJsonElement(normalizedRaw)
                    .jsonObject["blocked"]
                    ?.jsonArray
                    ?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                    .orEmpty()
                    .asSequence()
                    .map { it.trim().lowercase() }
                    .filter { it.isNotEmpty() }
                    .toSet()
            }.getOrNull()

        if (fromJson != null) return fromJson

        // Fallback für Alt-Werte: csv wie "club_a,club_b"
        return normalizedRaw
            .split(',')
            .asSequence()
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()
    }
}
