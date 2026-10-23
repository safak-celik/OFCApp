package com.example.ofcapp.data.repository.clubstats

import com.example.ofcapp.config.ClubDefinition
import com.russhwolf.settings.Settings
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class RecentClubsRepository(private val settings: Settings = Settings()) {
    private val json = Json { ignoreUnknownKeys = true }

    fun load(): Result<List<ClubDefinition>> = runCatching {
        val stored = settings.getStringOrNull(KEY) ?: return@runCatching emptyList()
        json.decodeFromString<List<StoredClub>>(stored)
            .map {
                require(it.clubId.isNotBlank() && it.platform.isNotBlank() && it.name.isNotBlank()) {
                    "Invalid recent club entry"
                }
                ClubDefinition(it.key, it.clubId, it.platform, it.name)
            }
            .distinctBy { it.platform.lowercase() to it.eaClubId }
            .take(LIMIT)
    }

    fun record(club: ClubDefinition): Result<List<ClubDefinition>> = runCatching {
        val clubs = (listOf(club) + load().getOrThrow())
            .distinctBy { it.platform.lowercase() to it.eaClubId }
            .take(LIMIT)
        settings.putString(
            KEY,
            json.encodeToString(clubs.map { StoredClub(it.key, it.eaClubId, it.platform, it.displayName) }),
        )
        clubs
    }

    fun clear(): Result<Unit> = runCatching { settings.remove(KEY) }

    @Serializable
    private data class StoredClub(val key: String, val clubId: String, val platform: String, val name: String)

    private companion object {
        const val KEY = "recent_browsed_clubs_v1"
        const val LIMIT = 10
    }
}
