package com.example.clubsrating.feature.team.data

import com.example.clubsrating.feature.team.domain.membership.EaRosterCache
import com.russhwolf.settings.Settings
import kotlinx.serialization.json.Json

class SettingsEaRosterCache(private val settings: Settings) : EaRosterCache {
    override fun load(teamId: String): List<String> {
        val raw = settings.getStringOrNull(key(teamId)) ?: return emptyList()
        return runCatching { Json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    override fun save(
        teamId: String,
        names: List<String>,
    ) {
        settings.putString(key(teamId), Json.encodeToString(names))
    }

    private fun key(teamId: String) = "ea_roster_$teamId"
}
