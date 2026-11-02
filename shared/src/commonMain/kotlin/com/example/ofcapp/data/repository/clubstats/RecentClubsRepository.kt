package com.example.ofcapp.data.repository.clubstats

import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.demo.DemoTeam
import com.russhwolf.settings.Settings
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class RecentClubsRepository(private val settings: Settings = Settings()) {
    private val json = Json { ignoreUnknownKeys = true }
    private val demoClubs = mutableMapOf<String, List<ClubDefinition>>()

    fun load(): Result<List<ClubDefinition>> = runCatching { readClubs(RECENT_KEY).take(RECENT_LIMIT) }

    fun loadFavorites(): Result<List<ClubDefinition>> = runCatching {
        readClubs(FAVORITES_KEY).also { check(it.size <= FAVORITES_LIMIT) { "Too many saved favorites" } }
    }

    private fun readClubs(key: String): List<ClubDefinition> {
        if (DemoTeam.isSession) return demoClubs[key].orEmpty()
        val stored = settings.getStringOrNull(key) ?: return emptyList()
        return json.decodeFromString<List<StoredClub>>(stored)
            .map {
                require(it.clubId.isNotBlank() && it.platform.isNotBlank() && it.name.isNotBlank()) {
                    "Invalid saved club entry"
                }
                ClubDefinition(it.key, it.clubId, it.platform, it.name)
            }
            .distinctBy { it.platform.lowercase() to it.eaClubId }
    }

    fun record(club: ClubDefinition): Result<List<ClubDefinition>> = runCatching {
        val clubs = (listOf(club) + load().getOrThrow())
            .distinctBy { it.platform.lowercase() to it.eaClubId }
            .take(RECENT_LIMIT)
        saveClubs(RECENT_KEY, clubs)
        clubs
    }

    fun toggleFavorite(club: ClubDefinition): Result<List<ClubDefinition>> = runCatching {
        val favorites = loadFavorites().getOrThrow()
        val updated = if (favorites.any { it.sameClubAs(club) }) {
            favorites.filterNot { it.sameClubAs(club) }
        } else {
            check(favorites.size < FAVORITES_LIMIT) { "Maximal $FAVORITES_LIMIT Favoriten möglich." }
            listOf(club) + favorites
        }
        saveClubs(FAVORITES_KEY, updated)
        updated
    }

    private fun ClubDefinition.sameClubAs(other: ClubDefinition) = platform.equals(other.platform, ignoreCase = true) && eaClubId == other.eaClubId

    private fun saveClubs(
        key: String,
        clubs: List<ClubDefinition>,
    ) {
        if (DemoTeam.isSession) {
            demoClubs[key] = clubs
            return
        }
        settings.putString(key, json.encodeToString(clubs.map { StoredClub(it.key, it.eaClubId, it.platform, it.displayName) }))
    }

    fun clear(): Result<Unit> = runCatching {
        if (DemoTeam.isSession) {
            demoClubs[RECENT_KEY] = emptyList()
        } else {
            settings.remove(RECENT_KEY)
        }
    }

    @Serializable
    private data class StoredClub(val key: String, val clubId: String, val platform: String, val name: String)

    companion object {
        const val FAVORITES_LIMIT = 10
        private const val FAVORITES_KEY = "favorite_browsed_clubs_v1"
        private const val RECENT_KEY = "recent_browsed_clubs_v1"
        private const val RECENT_LIMIT = 10
    }
}
