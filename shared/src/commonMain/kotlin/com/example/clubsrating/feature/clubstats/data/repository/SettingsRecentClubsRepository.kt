package com.example.clubsrating.feature.clubstats.data.repository

import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.demo.DemoTeam
import com.example.clubsrating.feature.clubstats.domain.model.FavoriteMatchSubscription
import com.example.clubsrating.feature.clubstats.domain.repository.RecentClubsRepository
import com.russhwolf.settings.Settings
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class SettingsRecentClubsRepository(private val settings: Settings = Settings()) : RecentClubsRepository {
    private val json = Json { ignoreUnknownKeys = true }
    private val demoClubs = mutableMapOf(
        FAVORITES_KEY to listOf(DemoTeam.opponents[0].club, DemoTeam.opponents[1].club),
        RECENT_KEY to listOf(DemoTeam.opponents[2].club, DemoTeam.club),
    )

    /** Subscriptions that older app versions stored on the device. Only used to pick which legacy favorites to keep. */
    private fun legacySubscribedKeys(): Set<String> {
        if (DemoTeam.isSession) return emptySet()
        val stored = settings.getStringOrNull(MATCH_SUBSCRIPTIONS_KEY) ?: return emptySet()
        return json.decodeFromString<List<FavoriteMatchSubscription>>(stored).map { it.key }.toSet()
    }

    override fun load(): Result<List<ClubDefinition>> = runCatching {
        val favorites = loadFavorites().getOrThrow()
        val stored = readClubs(RECENT_KEY)
        val recent = limitHistory(stored, favorites)
        if (recent != stored) saveClubs(RECENT_KEY, recent)
        recent
    }

    override fun loadFavorites(): Result<List<ClubDefinition>> = runCatching {
        val favorites = readClubs(FAVORITES_KEY)
        if (favorites.size <= RecentClubsRepository.FAVORITES_LIMIT) {
            favorites
        } else {
            val subscribedKeys = legacySubscribedKeys()
            val priority = favorites.filter { ClubDefinition.eaSearchKey(it.platform, it.eaClubId) in subscribedKeys }
            val retainedKeys = (priority + favorites).distinctBy { it.platform.lowercase() to it.eaClubId }
                .take(RecentClubsRepository.FAVORITES_LIMIT).map { ClubDefinition.eaSearchKey(it.platform, it.eaClubId) }.toSet()
            val retained = favorites.filter { ClubDefinition.eaSearchKey(it.platform, it.eaClubId) in retainedKeys }
            saveClubs(FAVORITES_KEY, retained)
            retained
        }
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

    override fun record(club: ClubDefinition): Result<List<ClubDefinition>> = runCatching {
        val favorites = loadFavorites().getOrThrow()
        val clubs = limitHistory(listOf(club) + readClubs(RECENT_KEY), favorites)
        saveClubs(RECENT_KEY, clubs)
        clubs
    }

    override fun toggleFavorite(club: ClubDefinition): Result<List<ClubDefinition>> = runCatching {
        val favorites = loadFavorites().getOrThrow()
        val history = readClubs(RECENT_KEY)
        val updated = if (favorites.any { it.sameClubAs(club) }) {
            favorites.filterNot { it.sameClubAs(club) }
        } else {
            check(favorites.size < RecentClubsRepository.FAVORITES_LIMIT) {
                "Maximal ${RecentClubsRepository.FAVORITES_LIMIT} Favoriten möglich."
            }
            listOf(club) + favorites
        }
        val updatedHistory = limitHistory(history, updated)
        saveClubs(FAVORITES_KEY, updated)
        saveClubs(RECENT_KEY, updatedHistory)
        updated
    }

    private fun ClubDefinition.sameClubAs(other: ClubDefinition) = platform.equals(other.platform, ignoreCase = true) && eaClubId == other.eaClubId

    private fun limitHistory(
        clubs: List<ClubDefinition>,
        favorites: List<ClubDefinition>,
    ): List<ClubDefinition> = clubs
        .distinctBy { it.platform.lowercase() to it.eaClubId }
        .filterNot { recent -> favorites.any { it.sameClubAs(recent) } }
        .take(RecentClubsRepository.HISTORY_LIMIT)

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

    override fun clear(): Result<Unit> = runCatching {
        if (DemoTeam.isSession) {
            demoClubs[RECENT_KEY] = emptyList()
        } else {
            settings.remove(RECENT_KEY)
        }
    }

    @Serializable
    private data class StoredClub(val key: String, val clubId: String, val platform: String, val name: String)

    companion object {
        private const val FAVORITES_KEY = "favorite_browsed_clubs_v1"
        private const val MATCH_SUBSCRIPTIONS_KEY = "favorite_match_subscriptions_v1"
        private const val RECENT_KEY = "recent_browsed_clubs_v1"
    }
}
