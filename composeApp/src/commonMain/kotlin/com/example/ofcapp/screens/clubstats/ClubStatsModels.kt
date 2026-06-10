package com.example.ofcapp.screens.clubstats

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ofcapp.utils.AppColors
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

data class ClubStats(
    val clubName: String,
    val totalMatches: Int,
    val wins: Int,
    val draws: Int,
    val losses: Int,
    val players: List<String> = emptyList(),
    val playerStats: List<ClubPlayerStats> = emptyList(),
    val playersByCategory: Map<ClubPlayerCategory, List<String>> = ClubPlayerCategory.emptyMap(),
    val recentResults: List<String> = emptyList(),
)

enum class ProClubMatchType(val apiValue: String) {
    LEAGUE("leagueMatch"),
    PLAYOFFS("playoffMatch"),
    FRIENDLIES("friendlyMatch"),
}

enum class ClubPlayerCategory {
    GOALKEEPER,
    DEFENDER,
    MIDFIELDER,
    STRIKER,
    UNKNOWN,
    ;

    companion object {
        fun emptyMap(): Map<ClubPlayerCategory, List<String>> = mapOf(
            GOALKEEPER to emptyList(),
            DEFENDER to emptyList(),
            MIDFIELDER to emptyList(),
            STRIKER to emptyList(),
        )
    }
}

data class ClubPlayerStats(val playerName: String, val matches: Int, val goals: Int, val assists: Int)

enum class ClubTopPerformerFilter(val label: String) {
    SCORER("Scores"),
    ASSIST("Assists"),
}

data class TopPerformerCardUiModel(
    val playerName: String,
    val value: Int,
)

data class ClubPlayerCategorySectionUi(
    val category: ClubPlayerCategory,
    val players: List<String>,
)

internal object ClubStatsParser {
    fun parse(
        rawJson: String,
        clubId: String,
        clubName: String,
    ): ClubStats {
        val root = kotlinx.serialization.json.Json.parseToJsonElement(rawJson)
        val candidate =
            findClubNode(root, clubId)
                ?: throw IllegalStateException("Die Club-Statistiken konnten in der EA-Antwort nicht gefunden werden.")

        val wins = findInt(candidate, setOf("wins", "win")) ?: 0
        val draws = findInt(candidate, setOf("ties", "draws", "draw")) ?: 0
        val losses = findInt(candidate, setOf("losses", "loss")) ?: 0
        val totalMatches =
            findInt(candidate, setOf("gamesPlayed", "matchesPlayed", "games", "matches"))
                ?: (wins + draws + losses)

        return ClubStats(
            clubName = clubName,
            totalMatches = totalMatches,
            wins = wins,
            draws = draws,
            losses = losses,
        )
    }

    fun parseMemberNames(rawJson: String): List<String> {
        val root = kotlinx.serialization.json.Json.parseToJsonElement(rawJson)
        val names = linkedSetOf<String>()
        collectNames(root, names)
        return names.toList()
    }

    fun parsePlayersByCategory(rawJson: String): Map<ClubPlayerCategory, List<String>> {
        val root = kotlinx.serialization.json.Json.parseToJsonElement(rawJson)
        val names = linkedSetOf<String>()
        collectNames(root, names)

        val displayNameByNormalized = linkedMapOf<String, String>()
        names.forEach { playerName -> displayNameByNormalized[playerName.trim().lowercase()] = playerName }

        val categoryByNormalizedName = linkedMapOf<String, ClubPlayerCategory>()
        collectMemberCategories(root, categoryByNormalizedName, displayNameByNormalized)

        val grouped = mutableMapOf(
            ClubPlayerCategory.GOALKEEPER to mutableListOf<String>(),
            ClubPlayerCategory.DEFENDER to mutableListOf<String>(),
            ClubPlayerCategory.MIDFIELDER to mutableListOf<String>(),
            ClubPlayerCategory.STRIKER to mutableListOf<String>(),
        )

        val orderedNames =
            if (names.isNotEmpty()) {
                names.toList()
            } else {
                categoryByNormalizedName.keys.map { normalizedName -> displayNameByNormalized[normalizedName] ?: normalizedName }
            }
        orderedNames.forEach { playerName ->
            val category =
                categoryByNormalizedName[playerName.trim().lowercase()]
                    ?.takeIf { it != ClubPlayerCategory.UNKNOWN }
                    ?: ClubPlayerCategory.MIDFIELDER
            grouped.getValue(category) += playerName
        }

        return grouped
    }

    fun parsePlayerStats(
        rawJson: String,
        playerName: String,
    ): ClubPlayerStats? {
        val normalizedPlayerName = playerName.trim().lowercase()
        if (normalizedPlayerName.isEmpty()) return null

        val root = kotlinx.serialization.json.Json.parseToJsonElement(rawJson)
        val playerNode = findPlayerNode(root, normalizedPlayerName) ?: return null

        val matches =
            findInt(
                playerNode,
                setOf("gamesPlayed", "matchesPlayed", "games", "matches", "appearances"),
            ) ?: 0
        val goals = findInt(playerNode, setOf("goals", "goal")) ?: 0
        val assists = findInt(playerNode, setOf("assists", "assist")) ?: 0

        return ClubPlayerStats(
            playerName = playerName,
            matches = matches,
            goals = goals,
            assists = assists,
        )
    }

    fun parseAllPlayerStats(rawJson: String): List<ClubPlayerStats> {
        val root = kotlinx.serialization.json.Json.parseToJsonElement(rawJson)
        val statsByNormalizedName = linkedMapOf<String, ClubPlayerStats>()
        collectAllPlayerStats(root, statsByNormalizedName)
        return statsByNormalizedName.values.toList()
    }

    fun parsePlayerStatsFromHtml(
        rawHtml: String,
        playerName: String,
    ): ClubPlayerStats? {
        val normalizedPlayerName = playerName.trim()
        if (normalizedPlayerName.isEmpty()) return null

        val escapedPlayerName = Regex.escape(normalizedPlayerName)
        val compactHtml = rawHtml.replace("\n", " ").replace("\r", " ")

        val rowMatch =
            Regex(
                pattern = "(?i)(<tr[^>]*>.*?$escapedPlayerName.*?</tr>)",
            ).find(compactHtml)?.groupValues?.getOrNull(1)

        val listItemMatch =
            Regex(
                pattern = "(?i)(<li[^>]*>.*?$escapedPlayerName.*?</li>)",
            ).find(compactHtml)?.groupValues?.getOrNull(1)

        val genericMatch =
            Regex(
                pattern = "(?i)([^<]{0,120}$escapedPlayerName[^<]{0,220})",
            ).find(compactHtml)?.groupValues?.getOrNull(1)

        val context = rowMatch ?: listItemMatch ?: genericMatch ?: return null

        val numbers =
            Regex("\\d+").findAll(context)
                .map { it.value.toIntOrNull() }
                .filterNotNull()
                .toList()
        if (numbers.isEmpty()) return null

        val matches = numbers.getOrElse(0) { 0 }
        val goals = numbers.getOrElse(1) { 0 }
        val assists = numbers.getOrElse(2) { 0 }

        return ClubPlayerStats(
            playerName = normalizedPlayerName,
            matches = matches,
            goals = goals,
            assists = assists,
        )
    }

    fun parseRecentResults(
        rawJson: String,
        clubId: String,
        maxResults: Int = 5,
    ): List<String> {
        val root = kotlinx.serialization.json.Json.parseToJsonElement(rawJson)
        val collected = mutableListOf<Pair<Long?, String>>()
        collectRecentResults(root, clubId, collected)

        return collected
            .distinctBy { (timestamp, score) -> "${timestamp ?: Long.MIN_VALUE}_$score" }
            .sortedByDescending { (timestamp, _) -> timestamp ?: Long.MIN_VALUE }
            .map { (_, score) -> score }
            .take(maxResults)
    }

    private fun findClubNode(
        element: JsonElement,
        clubId: String,
    ): JsonElement? = when (element) {
        is JsonObject -> {
            when {
                element[clubId] != null -> element[clubId]
                looksLikeClubStatsNode(element, clubId) -> element
                else -> element.values.firstNotNullOfOrNull { child -> findClubNode(child, clubId) }
            }
        }
        is JsonArray -> element.firstNotNullOfOrNull { child -> findClubNode(child, clubId) }
        else -> null
    }

    private fun findPlayerNode(
        element: JsonElement,
        normalizedPlayerName: String,
    ): JsonElement? = when (element) {
        is JsonObject -> {
            val hasPlayerName =
                element.any { (key, value) ->
                    key.lowercase() in MEMBER_NAME_KEYS &&
                        (value as? JsonPrimitive)?.contentOrNull
                            ?.trim()
                            ?.lowercase() == normalizedPlayerName
                }
            if (hasPlayerName) {
                element
            } else {
                element.values.firstNotNullOfOrNull { child -> findPlayerNode(child, normalizedPlayerName) }
            }
        }
        is JsonArray -> element.firstNotNullOfOrNull { child -> findPlayerNode(child, normalizedPlayerName) }
        else -> null
    }

    private fun collectRecentResults(
        element: JsonElement,
        clubId: String,
        collector: MutableList<Pair<Long?, String>>,
    ) {
        when (element) {
            is JsonObject -> {
                parseRecentResult(element, clubId)?.let { collector += it }
                element.values.forEach { child -> collectRecentResults(child, clubId, collector) }
            }
            is JsonArray -> element.forEach { child -> collectRecentResults(child, clubId, collector) }
            else -> Unit
        }
    }

    private fun parseRecentResult(
        node: JsonObject,
        clubId: String,
    ): Pair<Long?, String>? {
        val clubsNode =
            node.entries.firstNotNullOfOrNull { (key, value) ->
                if (key.lowercase() in MATCH_CLUB_KEYS) value as? JsonObject else null
            } ?: return null

        val ownNode = clubsNode[clubId] as? JsonObject ?: return null
        val opponentNode =
            clubsNode.entries.firstOrNull { (key, value) ->
                key != clubId && value is JsonObject
            }?.value as? JsonObject ?: return null

        val ourGoals = findInt(ownNode, MATCH_GOAL_KEYS) ?: return null
        val opponentGoals = findInt(opponentNode, MATCH_GOAL_KEYS) ?: return null
        val timestamp = findLong(node, MATCH_TIME_KEYS)

        return timestamp to "$ourGoals:$opponentGoals"
    }

    private fun looksLikeClubStatsNode(
        element: JsonObject,
        clubId: String,
    ): Boolean {
        val clubIdMatches = findInt(element, setOf("clubId", "clubID", "id"))?.toString() == clubId
        val hasStatsKeys =
            setOf("wins", "ties", "draws", "losses", "gamesPlayed", "matchesPlayed", "games")
                .any { key -> findInt(element, setOf(key)) != null }
        return clubIdMatches || hasStatsKeys
    }

    private fun findInt(
        element: JsonElement,
        keys: Set<String>,
    ): Int? = when (element) {
        is JsonObject -> {
            element.entries.firstNotNullOfOrNull { (key, value) ->
                if (key in keys || key.lowercase() in keys) {
                    value.toIntValue()
                } else {
                    findInt(value, keys)
                }
            }
        }
        is JsonArray -> element.firstNotNullOfOrNull { child -> findInt(child, keys) }
        else -> null
    }

    private fun findLong(
        element: JsonElement,
        keys: Set<String>,
    ): Long? = when (element) {
        is JsonObject -> {
            element.entries.firstNotNullOfOrNull { (key, value) ->
                if (key in keys || key.lowercase() in keys) {
                    value.toLongValue()
                } else {
                    findLong(value, keys)
                }
            }
        }
        is JsonArray -> element.firstNotNullOfOrNull { child -> findLong(child, keys) }
        else -> null
    }

    private fun JsonElement.toIntValue(): Int? = when (this) {
        is JsonPrimitive -> intOrNull ?: contentOrNull?.toIntOrNull()
        JsonNull -> null
        else -> null
    }

    private fun JsonElement.toLongValue(): Long? = when (this) {
        is JsonPrimitive -> contentOrNull?.toLongOrNull()
        JsonNull -> null
        else -> null
    }

    private fun collectNames(
        element: JsonElement,
        collector: MutableSet<String>,
    ) {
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

    private fun collectMemberCategories(
        element: JsonElement,
        collector: MutableMap<String, ClubPlayerCategory>,
        displayNameByNormalized: MutableMap<String, String>,
    ) {
        when (element) {
            is JsonObject -> {
                val memberName =
                    element.entries.firstNotNullOfOrNull { (key, value) ->
                        if (key.lowercase() in MEMBER_NAME_KEYS) {
                            (value as? JsonPrimitive)?.contentOrNull?.trim()
                        } else {
                            null
                        }
                    }.orEmpty()

                if (memberName.isNotEmpty() && memberName.length <= 32 && memberName.lowercase() !in IGNORED_NAMES) {
                    val normalizedName = memberName.lowercase()
                    if (!displayNameByNormalized.containsKey(normalizedName)) {
                        displayNameByNormalized[normalizedName] = memberName
                    }
                    val parsedCategory = extractCategoryFromObject(element)
                    val existing = collector[normalizedName]
                    if (existing == null || (existing == ClubPlayerCategory.UNKNOWN && parsedCategory != ClubPlayerCategory.UNKNOWN)) {
                        collector[normalizedName] = parsedCategory
                    }
                }

                element.values.forEach { child -> collectMemberCategories(child, collector, displayNameByNormalized) }
            }
            is JsonArray -> element.forEach { child -> collectMemberCategories(child, collector, displayNameByNormalized) }
            else -> Unit
        }
    }

    private fun collectAllPlayerStats(
        element: JsonElement,
        collector: MutableMap<String, ClubPlayerStats>,
    ) {
        when (element) {
            is JsonObject -> {
                val memberName =
                    element.entries.firstNotNullOfOrNull { (key, value) ->
                        if (key.lowercase() in MEMBER_NAME_KEYS) {
                            (value as? JsonPrimitive)?.contentOrNull?.trim()
                        } else {
                            null
                        }
                    }.orEmpty()

                if (memberName.isNotEmpty() && memberName.length <= 32 && memberName.lowercase() !in IGNORED_NAMES) {
                    val matches = findInt(element, MEMBER_MATCH_KEYS) ?: 0
                    val goals = findInt(element, MEMBER_GOAL_KEYS) ?: 0
                    val assists = findInt(element, MEMBER_ASSIST_KEYS) ?: 0
                    val normalizedName = memberName.lowercase()
                    val nextEntry =
                        ClubPlayerStats(
                            playerName = memberName,
                            matches = matches,
                            goals = goals,
                            assists = assists,
                        )

                    val currentEntry = collector[normalizedName]
                    if (currentEntry == null || nextEntry.matches >= currentEntry.matches) {
                        collector[normalizedName] = nextEntry
                    }
                }

                element.values.forEach { child -> collectAllPlayerStats(child, collector) }
            }
            is JsonArray -> element.forEach { child -> collectAllPlayerStats(child, collector) }
            else -> Unit
        }
    }

    private fun extractCategoryFromObject(node: JsonObject): ClubPlayerCategory {
        val positionValue = findStringValue(node, MEMBER_POSITION_KEYS)
        return positionValue.toCategory()
    }

    private fun findStringValue(
        element: JsonElement,
        keys: Set<String>,
    ): String? = when (element) {
        is JsonObject -> {
            element.entries.firstNotNullOfOrNull { (key, value) ->
                if (key in keys || key.lowercase() in keys) {
                    (value as? JsonPrimitive)?.contentOrNull
                } else {
                    findStringValue(value, keys)
                }
            }
        }
        is JsonArray -> element.firstNotNullOfOrNull { child -> findStringValue(child, keys) }
        else -> null
    }

    private fun String?.toCategory(): ClubPlayerCategory {
        val normalized = this?.trim().orEmpty().uppercase().replace(Regex("[^A-Z0-9]"), "")
        if (normalized.isEmpty()) return ClubPlayerCategory.UNKNOWN

        return when {
            normalized in GOALKEEPER_NUMERIC_CODES -> ClubPlayerCategory.GOALKEEPER
            normalized in DEFENDER_NUMERIC_CODES -> ClubPlayerCategory.DEFENDER
            normalized in MIDFIELDER_NUMERIC_CODES -> ClubPlayerCategory.MIDFIELDER
            normalized in STRIKER_NUMERIC_CODES -> ClubPlayerCategory.STRIKER
            normalized in GOALKEEPER_CODES || normalized.contains("GOALKEEPER") || normalized.contains("KEEPER") -> ClubPlayerCategory.GOALKEEPER
            normalized in DEFENDER_CODES || normalized.contains("DEF") || normalized.contains("BACK") -> ClubPlayerCategory.DEFENDER
            normalized in MIDFIELDER_CODES || normalized.contains("MID") -> ClubPlayerCategory.MIDFIELDER
            normalized in STRIKER_CODES ||
                normalized.contains(
                    "STRIKER",
                ) ||
                normalized.contains("FORWARD") ||
                normalized.contains("ATT") -> ClubPlayerCategory.STRIKER
            else -> ClubPlayerCategory.UNKNOWN
        }
    }

    private val MEMBER_NAME_KEYS =
        setOf(
            "name",
            "membername",
            "memberName",
            "personaName",
            "proName",
            "playerName",
        )

    private val MEMBER_POSITION_KEYS =
        setOf(
            "position",
            "pos",
            "preferredposition",
            "favoriteposition",
            "favposition",
            "preferredPosition",
            "favoritePosition",
            "favPosition",
            "proposition",
            "proPosition",
            "propos",
            "proPos",
            "avatarposition",
            "avatarPosition",
            "playstyleposition",
            "playStylePosition",
            "positionname",
            "positionName",
            "role",
        )

    private val MEMBER_MATCH_KEYS = setOf("gamesplayed", "matchesplayed", "games", "matches", "appearances")
    private val MEMBER_GOAL_KEYS = setOf("goals", "goal")
    private val MEMBER_ASSIST_KEYS = setOf("assists", "assist")

    private val GOALKEEPER_CODES = setOf("GK", "GK1", "TW")
    private val DEFENDER_CODES = setOf("CB", "LCB", "RCB", "LB", "RB", "LWB", "RWB", "SW", "DEF")
    private val MIDFIELDER_CODES = setOf("CDM", "CM", "LCM", "RCM", "CAM", "LAM", "RAM", "LM", "RM", "MID")
    private val STRIKER_CODES = setOf("ST", "CF", "LF", "RF", "LW", "RW", "LS", "RS", "ATT", "FWD", "FW")

    // EA nutzt in einigen Antworten numerische Positions-IDs (0..27).
    private val GOALKEEPER_NUMERIC_CODES = setOf("0")
    private val DEFENDER_NUMERIC_CODES = setOf("1", "2", "3", "4", "5", "6", "7", "8")
    private val MIDFIELDER_NUMERIC_CODES = setOf("9", "10", "11", "12", "13", "14", "15", "16", "17", "18", "19")
    private val STRIKER_NUMERIC_CODES = setOf("20", "21", "22", "23", "24", "25", "26", "27")

    private val MATCH_CLUB_KEYS = setOf("clubs", "club", "clubstats", "teamstats")
    private val MATCH_GOAL_KEYS = setOf("goals", "goalsscored", "score", "teamscore", "clubgoals")
    private val MATCH_TIME_KEYS = setOf("timestamp", "matchtime", "matchtimestamp", "utctime", "time")

    private val IGNORED_NAMES = setOf("otis pro club")
}

enum class MatchResult { WIN, DRAW, LOSS, UNKNOWN }

fun String.toMatchResult(): MatchResult {
    val parts = split(":")
    if (parts.size != 2) return MatchResult.UNKNOWN
    val own = parts[0].trim().toIntOrNull() ?: return MatchResult.UNKNOWN
    val opp = parts[1].trim().toIntOrNull() ?: return MatchResult.UNKNOWN
    return when {
        own > opp -> MatchResult.WIN
        own < opp -> MatchResult.LOSS
        else -> MatchResult.DRAW
    }
}

@Composable
fun MatchResult.resultIcon(): ImageVector = when (this) {
    MatchResult.WIN -> Icons.Default.Check
    MatchResult.LOSS -> Icons.Default.Close
    MatchResult.DRAW, MatchResult.UNKNOWN -> Icons.Default.Remove
}

fun MatchResult.resultColor(): Color = when (this) {
    MatchResult.WIN -> AppColors.PrimaryGreen
    MatchResult.LOSS -> AppColors.ErrorRed
    MatchResult.DRAW -> AppColors.WarningOrange
    MatchResult.UNKNOWN -> AppColors.NeutralGray
}

/**
 * Calculates win/draw/loss sweep angles and percentages for a pie chart.
 * Returns a [PieChartData] or null if there are no matches.
 */
data class PieChartData(
    val winsSweep: Float,
    val drawsSweep: Float,
    val lossesSweep: Float,
    val winsPercent: Int,
    val drawsPercent: Int,
    val lossesPercent: Int,
)

fun computePieChartData(
    wins: Int,
    draws: Int,
    losses: Int,
): PieChartData? {
    val total = (wins + draws + losses).coerceAtLeast(0)
    if (total == 0) return null
    val winsSweep = 360f * wins / total.toFloat()
    val drawsSweep = 360f * draws / total.toFloat()
    val lossesSweep = 360f - winsSweep - drawsSweep
    val winsPercent = ((wins.toDouble() / total) * 100.0).toInt()
    val drawsPercent = ((draws.toDouble() / total) * 100.0).toInt()
    val lossesPercent = 100 - winsPercent - drawsPercent
    return PieChartData(winsSweep, drawsSweep, lossesSweep, winsPercent, drawsPercent, lossesPercent)
}
