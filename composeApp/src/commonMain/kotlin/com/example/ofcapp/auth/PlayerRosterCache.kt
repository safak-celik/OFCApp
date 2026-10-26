package com.example.ofcapp.auth

import com.example.ofcapp.config.ClubDefinition
import com.russhwolf.settings.Settings
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class PlayerRosterCache(private val settings: Settings = Settings()) {
    fun load(club: ClubDefinition): Result<List<String>> = runCatching {
        val stored = settings.getStringOrNull(key(club)) ?: return@runCatching emptyList()
        val roster = Json.decodeFromString<StoredRoster>(stored)
        check(roster.eaClubId == club.eaClubId && roster.platform.equals(club.platform, ignoreCase = true)) {
            "Gespeicherte Spielerliste gehört zu einer anderen Mannschaft."
        }
        check(roster.players.isNotEmpty() && roster.players.all { it.isNotBlank() }) {
            "Gespeicherte Spielerliste ist ungültig."
        }
        roster.players
    }

    fun save(
        club: ClubDefinition,
        players: List<String>,
    ): Result<Unit> = runCatching {
        val names = players.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        require(names.isNotEmpty()) { "Eine leere Spielerliste kann nicht gespeichert werden." }
        settings.putString(key(club), Json.encodeToString(StoredRoster(club.eaClubId, club.platform, names)))
    }

    private fun key(club: ClubDefinition): String = "club_players_v1_${club.key.trim().lowercase()}"

    @Serializable
    private data class StoredRoster(val eaClubId: String, val platform: String, val players: List<String>)
}
