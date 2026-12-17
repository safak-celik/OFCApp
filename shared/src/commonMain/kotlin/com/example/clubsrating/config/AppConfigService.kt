package com.example.clubsrating.config

import com.example.clubsrating.isAndroid
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.remoteconfig.remoteConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

interface AppConfigService {
    suspend fun checkAppStatus(): Result<Boolean>

    suspend fun loadMinimumAppVersion(): Result<String>

    suspend fun loadDynamicClubConfig(forceRefresh: Boolean = false): Result<DynamicClubConfig>
}

data class DynamicClubConfig(val clubs: List<ClubDefinition>, val blockedClubKeys: Set<String>)

class FirebaseAppConfigService : AppConfigService {
    override suspend fun checkAppStatus(): Result<Boolean> = runCatching {
        val remoteConfig = Firebase.remoteConfig

        // Fail-open: Ohne Remote-Value bleibt die App aktiv.
        remoteConfig.setDefaults(
            APP_ACTIVE_KEY to true,
        )

        remoteConfig.settings {
            minimumFetchInterval = REMOTE_CONFIG_FETCH_INTERVAL
        }

        remoteConfig.fetchAndActivate()

        remoteConfig.getValue(APP_ACTIVE_KEY).asBoolean()
    }

    override suspend fun loadMinimumAppVersion(): Result<String> = runCatching {
        val remoteConfig = Firebase.remoteConfig
        val key = if (isAndroid()) MIN_APP_VERSION_ANDROID_KEY else MIN_APP_VERSION_IOS_KEY

        // Fail-open: A blank default means no update is required.
        remoteConfig.setDefaults(key to "")
        remoteConfig.settings {
            minimumFetchInterval = REMOTE_CONFIG_FETCH_INTERVAL
        }
        remoteConfig.fetchAndActivate()

        remoteConfig.getValue(key).asString().trim()
    }

    override suspend fun loadDynamicClubConfig(forceRefresh: Boolean): Result<DynamicClubConfig> = runCatching {
        val remoteConfig = Firebase.remoteConfig
        remoteConfig.setDefaults(
            CLUBS_JSON_KEY to "{\"clubs\":[]}",
            BLOCKED_CLUBS_JSON_KEY to "{\"blocked\":[]}",
        )
        val fetchInterval = if (forceRefresh) 0.seconds else REMOTE_CONFIG_FETCH_INTERVAL
        remoteConfig.settings {
            minimumFetchInterval = fetchInterval
        }
        remoteConfig.fetchAndActivate()

        val clubsRaw = remoteConfig.getValue(CLUBS_JSON_KEY).asString()
        val blockedClubsRaw = remoteConfig.getValue(BLOCKED_CLUBS_JSON_KEY).asString()

        DynamicClubConfig(
            clubs = parseDynamicClubs(clubsRaw),
            blockedClubKeys = parseBlockedClubKeys(blockedClubsRaw),
        )
    }

    private companion object {
        private const val APP_ACTIVE_KEY = "is_app_active"
        private const val MIN_APP_VERSION_ANDROID_KEY = "min_app_version_android"
        private const val MIN_APP_VERSION_IOS_KEY = "min_app_version_ios"
        private const val BLOCKED_CLUBS_JSON_KEY = "blocked_clubs_json"
        private const val CLUBS_JSON_KEY = "clubs_catalog_json"
        private val REMOTE_CONFIG_FETCH_INTERVAL = 30.minutes

        private val configJson = Json { ignoreUnknownKeys = true }
    }

    private fun parseBlockedClubKeys(rawConfig: String): Set<String> {
        val normalizedRaw = rawConfig.trim()
        if (normalizedRaw.isEmpty()) return emptySet()

        // Primaerformat: {"blocked":["club_a","club_b"]}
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

        // Fallback fuer Alt-Werte: csv wie "club_a,club_b"
        return normalizedRaw
            .split(',')
            .asSequence()
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    private fun parseDynamicClubs(rawConfig: String): List<ClubDefinition> {
        val normalizedRaw = rawConfig.trim()
        if (normalizedRaw.isEmpty()) return emptyList()

        val jsonArray =
            runCatching {
                configJson
                    .parseToJsonElement(normalizedRaw)
                    .jsonObject["clubs"]
                    ?.jsonArray
                    .orEmpty()
            }.getOrDefault(emptyList())

        return jsonArray.mapNotNull { item ->
            val obj = item as? JsonObject ?: return@mapNotNull null
            val key = (obj["key"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            val eaClubId = (obj["eaClubId"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            val displayName = (obj["displayName"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            val platform = (obj["platform"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()

            if (key.isEmpty() || eaClubId.isEmpty() || displayName.isEmpty() || platform.isEmpty()) {
                null
            } else {
                ClubDefinition(
                    key = key,
                    eaClubId = eaClubId,
                    platform = platform,
                    displayName = displayName,
                )
            }
        }
    }
}
