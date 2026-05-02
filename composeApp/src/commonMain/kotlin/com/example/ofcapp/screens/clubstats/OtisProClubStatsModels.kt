package com.example.ofcapp.screens.clubstats

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

data class OtisProClubStats(
    val clubName: String,
    val totalMatches: Int,
    val wins: Int,
    val draws: Int,
    val losses: Int,
    val players: List<String> = emptyList()
)

internal object OtisProClubStatsParser {
    private const val CLUB_ID = "454995"

    fun parse(rawJson: String): OtisProClubStats {
        val root = kotlinx.serialization.json.Json.parseToJsonElement(rawJson)
        val candidate = findClubNode(root)
            ?: throw IllegalStateException("Die Club-Statistiken konnten in der EA-Antwort nicht gefunden werden.")

        val wins = findInt(candidate, setOf("wins", "win")) ?: 0
        val draws = findInt(candidate, setOf("ties", "draws", "draw")) ?: 0
        val losses = findInt(candidate, setOf("losses", "loss")) ?: 0
        val totalMatches = findInt(candidate, setOf("gamesPlayed", "matchesPlayed", "games", "matches"))
            ?: (wins + draws + losses)

        return OtisProClubStats(
            clubName = "Otis Pro Club",
            totalMatches = totalMatches,
            wins = wins,
            draws = draws,
            losses = losses
        )
    }

    fun parseMemberNames(rawJson: String): List<String> {
        val root = kotlinx.serialization.json.Json.parseToJsonElement(rawJson)
        val names = linkedSetOf<String>()
        collectNames(root, names)
        return names.toList()
    }

    fun parseMemberNamesFromHtml(rawHtml: String): List<String> {
        val names = linkedSetOf<String>()

        HTML_NAME_REGEXES.forEach { regex ->
            regex.findAll(rawHtml).forEach { match ->
                val parsed = match.groupValues.getOrNull(1).orEmpty().trim()
                if (parsed.isNotEmpty() && parsed.length <= 32 && parsed.lowercase() !in IGNORED_NAMES) {
                    names += parsed
                }
            }
        }

        return names.toList()
    }

    private fun findClubNode(element: JsonElement): JsonElement? {
        return when (element) {
            is JsonObject -> {
                when {
                    element[CLUB_ID] != null -> element[CLUB_ID]
                    looksLikeClubStatsNode(element) -> element
                    else -> element.values.firstNotNullOfOrNull(::findClubNode)
                }
            }
            is JsonArray -> element.firstNotNullOfOrNull(::findClubNode)
            else -> null
        }
    }

    private fun looksLikeClubStatsNode(element: JsonObject): Boolean {
        val clubIdMatches = findInt(element, setOf("clubId", "clubID", "id"))?.toString() == CLUB_ID
        val hasStatsKeys = setOf("wins", "ties", "draws", "losses", "gamesPlayed", "matchesPlayed", "games")
            .any { key -> findInt(element, setOf(key)) != null }
        return clubIdMatches || hasStatsKeys
    }

    private fun findInt(element: JsonElement, keys: Set<String>): Int? {
        return when (element) {
            is JsonObject -> {
                element.entries.firstNotNullOfOrNull { (key, value) ->
                    if (key in keys) {
                        value.toIntValue()
                    } else {
                        findInt(value, keys)
                    }
                }
            }
            is JsonArray -> element.firstNotNullOfOrNull { child -> findInt(child, keys) }
            else -> null
        }
    }

    private fun JsonElement.toIntValue(): Int? {
        return when (this) {
            is JsonPrimitive -> intOrNull ?: contentOrNull?.toIntOrNull()
            JsonNull -> null
            else -> null
        }
    }

    private fun collectNames(element: JsonElement, collector: MutableSet<String>) {
        when (element) {
            is JsonObject -> {
                element.forEach { (key, value) ->
                    if (key.lowercase() in MEMBER_NAME_KEYS) {
                        val parsed = (value as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
                        if (parsed.isNotEmpty() && parsed.length <= 32 && parsed.lowercase() !in IGNORED_NAMES) {
                            collector += parsed
                        }
                    }
                    collectNames(value, collector)
                }
            }
            is JsonArray -> element.forEach { child -> collectNames(child, collector) }
            else -> Unit
        }
    }

    private val MEMBER_NAME_KEYS = setOf(
        "name", "membername", "memberName", "personaName", "proName", "playerName"
    )

    private val HTML_NAME_REGEXES = listOf(
        Regex("\\\"memberName\\\"\\s*:\\s*\\\"([^\\\"]+)\\\""),
        Regex("\\\"personaName\\\"\\s*:\\s*\\\"([^\\\"]+)\\\""),
        Regex("\\\"proName\\\"\\s*:\\s*\\\"([^\\\"]+)\\\""),
        Regex("\\\"playerName\\\"\\s*:\\s*\\\"([^\\\"]+)\\\""),
        Regex("data-player-name=\\\"([^\\\"]+)\\\""),
        Regex("<span[^>]*class=\\\"[^\\\"]*member[^\\\"]*\\\"[^>]*>([^<]+)</span>")
    )

    private val IGNORED_NAMES = setOf("otis pro club")
}

