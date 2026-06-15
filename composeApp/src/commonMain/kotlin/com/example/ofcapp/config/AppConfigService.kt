package com.example.ofcapp.config

import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.remoteconfig.remoteConfig
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

interface AppConfigService {
    suspend fun checkAppStatus(clubKey: String): Result<Boolean>

    suspend fun loadDynamicClubConfig(forceRefresh: Boolean = false): Result<DynamicClubConfig>
}

data class DynamicClubConfig(
    val clubs: List<ClubDefinition>,
    val hostPlayersByClub: Map<String, List<String>>,
    val passwordOverridesByClub: Map<String, Map<String, String>>,
)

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

    override suspend fun loadDynamicClubConfig(forceRefresh: Boolean): Result<DynamicClubConfig> = runCatching {
        val remoteConfig = Firebase.remoteConfig
        remoteConfig.setDefaults(
            CLUBS_JSON_KEY to "{\"clubs\":[]}",
            CLUB_HOSTS_JSON_KEY to "{\"hosts\":{}}",
            CLUB_PASSWORDS_JSON_KEY to "{\"passwords\":{}}",
        )
        val fetchInterval = if (forceRefresh) 0.seconds else REMOTE_CONFIG_FETCH_INTERVAL
        remoteConfig.settings {
            minimumFetchInterval = fetchInterval
        }
        remoteConfig.fetchAndActivate()

        val clubsRaw = remoteConfig.getValue(CLUBS_JSON_KEY).asString()
        val hostsRaw = remoteConfig.getValue(CLUB_HOSTS_JSON_KEY).asString()
        val passwordsRaw = remoteConfig.getValue(CLUB_PASSWORDS_JSON_KEY).asString()

        DynamicClubConfig(
            clubs = parseDynamicClubs(clubsRaw),
            hostPlayersByClub = parseHostOverrides(hostsRaw),
            passwordOverridesByClub = parsePasswordOverrides(passwordsRaw),
        )
    }

    private companion object {
        private const val APP_ACTIVE_KEY = "is_app_active"
        private const val BLOCKED_CLUBS_JSON_KEY = "blocked_clubs_json"
        private const val CLUBS_JSON_KEY = "clubs_catalog_json"
        private const val CLUB_HOSTS_JSON_KEY = "club_hosts_json"
        private const val CLUB_PASSWORDS_JSON_KEY = "club_password_overrides_json"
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

    private fun parseHostOverrides(rawConfig: String): Map<String, List<String>> {
        val normalizedRaw = rawConfig.trim()
        if (normalizedRaw.isEmpty()) return emptyMap()

        val hostsNode =
            runCatching {
                configJson
                    .parseToJsonElement(normalizedRaw)
                    .jsonObject["hosts"]
                    ?.jsonObject
                    .orEmpty()
            }.getOrDefault(emptyMap())

        return hostsNode.mapValues { (_, value) ->
            (value as? JsonArray)
                .orEmpty()
                .mapNotNull { (it as? JsonPrimitive)?.contentOrNull?.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
        }
    }

    private fun parsePasswordOverrides(rawConfig: String): Map<String, Map<String, String>> {
        val normalizedRaw = rawConfig.trim()
        if (normalizedRaw.isEmpty()) return emptyMap()

        val passwordNode =
            runCatching {
                configJson
                    .parseToJsonElement(normalizedRaw)
                    .jsonObject["passwords"]
                    ?.jsonObject
                    .orEmpty()
            }.getOrDefault(emptyMap())

        return passwordNode.mapValues { (_, clubPasswordsNode) ->
            (clubPasswordsNode as? JsonObject)
                .orEmpty()
                .mapNotNull { (playerName, passwordNode) ->
                    val player = playerName.trim()
                    val password = (passwordNode as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
                    if (player.isEmpty() || password.isEmpty()) null else player to password
                }
                .toMap()
        }
    }
}
