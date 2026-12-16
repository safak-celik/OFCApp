package com.example.clubsrating.feature.clubstats.data.repository

import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.feature.clubstats.domain.model.ClubDivision
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchDetails
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchPlayerStats
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchResult
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchTeamStats
import com.example.clubsrating.feature.clubstats.domain.model.ClubPlayerCategory
import com.example.clubsrating.feature.clubstats.domain.model.ClubPlayerStats
import com.example.clubsrating.feature.clubstats.domain.model.ClubPlayoffSeason
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import com.example.clubsrating.feature.clubstats.domain.model.calculateTackleSuccessRate
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlin.math.roundToInt
import kotlin.time.Instant

internal object ClubStatsParser {
    fun parsePlayoffSeasons(rawJson: String): List<ClubPlayoffSeason> {
        val root = kotlinx.serialization.json.Json.parseToJsonElement(rawJson)
        require(root is JsonArray) { "EA liefert keine gültige Playoff-Historie." }
        return root.map { entry ->
            require(entry is JsonObject) { "EA liefert einen ungültigen Playoff-Eintrag." }
            val name = (entry["seasonName"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            val seasonId = (entry["seasonId"] as? JsonPrimitive)?.contentOrNull?.trim().orEmpty()
            val numberedSeason = Regex("(?:^|_)SEASON_(\\d+)$", RegexOption.IGNORE_CASE).find(name)?.groupValues?.get(1)
            val weeklySeason = Regex("^TXT_WEEKLY([ABFG])_NAME$", RegexOption.IGNORE_CASE).matchEntire(name)
                ?.groupValues?.get(1)?.uppercase()?.let { mapOf("A" to "A", "B" to "B", "F" to "C", "G" to "D")[it] }
            val season = numberedSeason?.trimStart('0')?.ifEmpty { "0" }
                ?: weeklySeason
                ?: seasonId.takeIf { it.isNotEmpty() && it.all(Char::isDigit) }?.trimStart('0')?.ifEmpty { "0" }
                ?: name.takeIf { it.isNotEmpty() }
                ?: throw IllegalArgumentException("EA liefert eine Playoff-Saison ohne Kennung.")
            val divisionId = (entry["bestDivision"] as? JsonPrimitive)?.intOrNull
            ClubPlayoffSeason(season = season, division = divisionId?.let(ClubDivision::fromEaId))
        }
    }

    fun parseCurrentDivision(
        rawJson: String,
        clubId: String,
    ): ClubDivision? = parseDivision(rawJson, clubId, "currentDivision")

    fun parseTopHundredRank(
        rawJson: String,
        clubId: String,
    ): Int? {
        val root = kotlinx.serialization.json.Json.parseToJsonElement(rawJson)
        val club = findClubById(root, clubId) ?: return null
        return (club["rank"] as? JsonPrimitive)?.intOrNull?.takeIf { it in 1..100 }
    }

    fun parseBestDivision(
        rawJson: String,
        clubId: String,
    ): ClubDivision? = parseDivision(rawJson, clubId, "bestDivision")

    private fun parseDivision(
        rawJson: String,
        clubId: String,
        field: String,
    ): ClubDivision? {
        val root = kotlinx.serialization.json.Json.parseToJsonElement(rawJson)
        val club = findClubById(root, clubId) ?: return null
        val id = (club[field] as? JsonPrimitive)?.intOrNull ?: return null
        return ClubDivision.fromEaId(id)
    }

    private fun findClubById(
        element: JsonElement,
        clubId: String,
    ): JsonObject? = when (element) {
        is JsonObject -> when {
            (element["clubId"] as? JsonPrimitive)?.contentOrNull == clubId -> element
            element[clubId] is JsonObject -> element[clubId] as JsonObject
            else -> element.values.firstNotNullOfOrNull { findClubById(it, clubId) }
        }
        is JsonArray -> element.firstNotNullOfOrNull { findClubById(it, clubId) }
        else -> null
    }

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
            goalsScored = findInt(candidate, setOf("goals"))?.takeIf { it >= 0 },
            goalsConceded = findInt(candidate, setOf("goalsAgainst", "goalsagainst"))?.takeIf { it >= 0 },
        )
    }

    fun parseMemberNames(rawJson: String): List<String> {
        val root = kotlinx.serialization.json.Json.parseToJsonElement(rawJson)
        val names = linkedSetOf<String>()
        collectNames(root, names)
        return names.toList()
    }

    fun parseClubSearchResults(
        rawJson: String,
        platform: String,
    ): List<ClubDefinition> {
        val root = kotlinx.serialization.json.Json.parseToJsonElement(rawJson)
        val clubsByPlatformAndId = linkedMapOf<String, ClubDefinition>()
        collectClubSearchResults(
            element = root,
            platform = platform,
            clubsByPlatformAndId = clubsByPlatformAndId,
        )
        return clubsByPlatformAndId.values.toList()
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
        val passSuccessRate = extractPassSuccessRate(playerNode)

        return ClubPlayerStats(
            playerName = playerName,
            matches = matches,
            goals = goals,
            assists = assists,
            passSuccessRate = passSuccessRate,
            tackleSuccessRate = extractTackleSuccessRate(playerNode),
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
            Regex("\\d+").findAll(context).mapNotNull { it.value.toIntOrNull() }
                .toList()
        if (numbers.isEmpty()) return null

        val matches = numbers.getOrElse(0) { 0 }
        val goals = numbers.getOrElse(1) { 0 }
        val assists = numbers.getOrElse(2) { 0 }
        val passSuccessRate = numbers.getOrElse(3) { 0 }.coerceIn(0, 100)

        return ClubPlayerStats(
            playerName = normalizedPlayerName,
            matches = matches,
            goals = goals,
            assists = assists,
            passSuccessRate = passSuccessRate,
        )
    }

    fun parseRecentResults(
        rawJson: String,
        clubId: String,
        maxResults: Int = 10,
    ): List<ClubMatchResult> {
        val root = kotlinx.serialization.json.Json.parseToJsonElement(rawJson)
        val collected = mutableListOf<ClubMatchResult>()
        collectRecentResults(root, clubId, collected)
        val seenMatchIds = mutableSetOf<String>()

        return collected
            .filter { it.matchId == null || seenMatchIds.add(it.matchId) }
            .sortedByDescending { it.playedAt }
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

    private fun collectClubSearchResults(
        element: JsonElement,
        platform: String,
        clubsByPlatformAndId: MutableMap<String, ClubDefinition>,
        objectKey: String? = null,
    ) {
        when (element) {
            is JsonObject -> {
                parseClubSearchResult(element, platform, objectKey)?.let { club ->
                    clubsByPlatformAndId["${club.platform.lowercase()}_${club.eaClubId}"] = club
                }
                element.entries.forEach { (key, value) ->
                    collectClubSearchResults(
                        element = value,
                        platform = platform,
                        clubsByPlatformAndId = clubsByPlatformAndId,
                        objectKey = key,
                    )
                }
            }
            is JsonArray -> {
                element.forEach { child ->
                    collectClubSearchResults(
                        element = child,
                        platform = platform,
                        clubsByPlatformAndId = clubsByPlatformAndId,
                    )
                }
            }
            else -> Unit
        }
    }

    private fun parseClubSearchResult(
        node: JsonObject,
        platform: String,
        objectKey: String?,
    ): ClubDefinition? {
        val clubId =
            findDirectString(node, CLUB_ID_KEYS)
                ?: objectKey
                    ?.trim()
                    ?.takeIf { candidate -> candidate.isNotEmpty() && candidate.all { it.isDigit() } }
                ?: return null
        val clubName = findDirectString(node, CLUB_NAME_KEYS)?.trim().orEmpty()
        if (clubName.isEmpty()) return null

        return ClubDefinition(
            key = ClubDefinition.eaSearchKey(platform = platform, eaClubId = clubId),
            eaClubId = clubId,
            platform = platform,
            displayName = clubName,
        )
    }

    private fun collectRecentResults(
        element: JsonElement,
        clubId: String,
        collector: MutableList<ClubMatchResult>,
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
    ): ClubMatchResult? {
        val clubsNode =
            node.entries.firstNotNullOfOrNull { (key, value) ->
                if (key.lowercase() in MATCH_CLUB_KEYS) value as? JsonObject else null
            } ?: return null

        val ownNode = clubsNode[clubId] as? JsonObject ?: return null
        val opponentEntry =
            clubsNode.entries.firstOrNull { (key, value) ->
                key != clubId && value is JsonObject
            } ?: return null
        val opponentNode = opponentEntry.value as? JsonObject ?: return null

        val ourGoals = findInt(ownNode, MATCH_GOAL_KEYS) ?: return null
        val opponentGoals = findInt(opponentNode, MATCH_GOAL_KEYS) ?: return null
        val timestamp = node.entries.firstNotNullOfOrNull { (key, value) ->
            if (key.lowercase() in MATCH_TIME_KEYS) value.toLongValue() else null
        }
            // EA timestamps are seconds; reject invalid dates beyond 9999-12-31 rather than displaying misleading dates.
            ?.takeIf { it in 1L..253402300799L }
        val opponentDetails = opponentNode["details"] as? JsonObject
        val opponentName = (opponentDetails?.get("name") as? JsonPrimitive)?.contentOrNull
            ?.trim()?.takeIf { it.isNotEmpty() }
            ?: (opponentNode["name"] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

        return ClubMatchResult(
            matchId = (node["matchId"] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() },
            opponentClubId = opponentEntry.key,
            opponentName = opponentName,
            ourGoals = ourGoals,
            opponentGoals = opponentGoals,
            playedAt = timestamp?.let { Instant.fromEpochSeconds(it) },
            details = parseMatchDetails(node, clubId, opponentEntry.key),
        )
    }

    private fun parseMatchDetails(
        node: JsonObject,
        clubId: String,
        opponentId: String,
    ): ClubMatchDetails? {
        val aggregate = node["aggregate"] as? JsonObject
        val players = node["players"] as? JsonObject
        val details = ClubMatchDetails(
            ourTeam = parseMatchTeamStats(aggregate?.get(clubId) as? JsonObject),
            opponentTeam = parseMatchTeamStats(aggregate?.get(opponentId) as? JsonObject),
            ourPlayers = parseMatchPlayers(players?.get(clubId) as? JsonObject),
            opponentPlayers = parseMatchPlayers(players?.get(opponentId) as? JsonObject),
        )
        return details.takeIf {
            it.hasComparableTeamStats || it.ourPlayers.isNotEmpty() || it.opponentPlayers.isNotEmpty()
        }
    }

    private fun parseMatchTeamStats(node: JsonObject?): ClubMatchTeamStats? {
        if (node == null) return null
        val stats = ClubMatchTeamStats(
            shots = node.matchInt("shots"),
            passesMade = node.matchInt("passesmade"),
        )
        return stats.takeIf { it.shots != null || it.passesMade != null }
    }

    private fun parseMatchPlayers(node: JsonObject?): List<ClubMatchPlayerStats> = node?.values.orEmpty().mapNotNull { value ->
        val player = value as? JsonObject ?: return@mapNotNull null
        val name = (player["playername"] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
            ?: return@mapNotNull null
        ClubMatchPlayerStats(
            name = name,
            position = (player["pos"] as? JsonPrimitive)?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() },
            secondsPlayed = player.matchInt("secondsPlayed"),
            rating = (player["rating"] as? JsonPrimitive)?.doubleOrNull?.takeIf { it.isFinite() && it >= 0.0 },
            goals = player.matchInt("goals"),
            assists = player.matchInt("assists"),
            shots = player.matchInt("shots"),
            passesMade = player.matchInt("passesmade"),
            passAttempts = player.matchInt("passattempts"),
            saves = player.matchInt("saves"),
            redCards = player.matchInt("redcards"),
            isManOfTheMatch = player.matchInt("mom") == 1,
            tacklesMade = player.matchInt("tacklesmade"),
            tackleAttempts = player.matchInt("tackleattempts"),
            interceptions = extractInterceptions(player),
        )
    }.sortedWith(compareByDescending<ClubMatchPlayerStats> { it.rating }.thenBy { it.name.lowercase() })

    private fun extractInterceptions(player: JsonObject): Int? {
        var interceptions = 0
        var hasEvents = false
        for (bucket in 0..3) {
            val events = (player["match_event_aggregate_$bucket"] as? JsonPrimitive)
                ?.takeIf { it.isString }?.contentOrNull?.trim() ?: return null
            if (events.isEmpty()) continue
            for (event in events.split(',')) {
                val pair = event.trim().split(':')
                if (pair.size != 2) return null
                val id = pair[0].trim().toIntOrNull()?.takeIf { it >= 0 } ?: return null
                val count = pair[1].trim().toIntOrNull()?.takeIf { it >= 0 } ?: return null
                hasEvents = true
                // FC 27 community research maps undocumented EA event 6 to interceptions.
                if (id == 6) {
                    if (count > Int.MAX_VALUE - interceptions) return null
                    interceptions += count
                }
            }
        }
        return interceptions.takeIf { hasEvents }
    }

    private fun JsonObject.matchInt(key: String): Int? =
        (this[key] as? JsonPrimitive)?.let { it.intOrNull ?: it.contentOrNull?.toIntOrNull() }?.takeIf { it >= 0 }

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
                    val passSuccessRate = extractPassSuccessRate(element)
                    val normalizedName = memberName.lowercase()
                    val nextEntry =
                        ClubPlayerStats(
                            playerName = memberName,
                            matches = matches,
                            goals = goals,
                            assists = assists,
                            passSuccessRate = passSuccessRate,
                            tackleSuccessRate = extractTackleSuccessRate(element),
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

    private fun findDirectString(
        element: JsonObject,
        keys: Set<String>,
    ): String? = element.entries.firstNotNullOfOrNull { (key, value) ->
        if (key in keys || key.lowercase() in keys) {
            (value as? JsonPrimitive)?.contentOrNull?.trim()
        } else {
            null
        }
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
                normalized.contains("STRIKER") ||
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

    private val CLUB_ID_KEYS = setOf("clubid", "clubId", "clubID", "id")
    private val CLUB_NAME_KEYS = setOf("name", "clubname", "clubName", "displayname", "displayName")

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
    private val MEMBER_PASS_SUCCESS_RATE_KEYS = setOf("passsuccessrate", "passsuccess", "passrate", "passaccuracy")
    private val MEMBER_PASS_COMPLETED_KEYS = setOf("passesmade", "passescompleted", "successfulpasses", "passescomplete")
    private val MEMBER_PASS_ATTEMPT_KEYS = setOf("passesattempted", "passtotal", "totalpasses", "passattempts")
    private val MEMBER_TACKLE_SUCCESS_RATE_KEYS = setOf("tacklesuccessrate")
    private val MEMBER_TACKLE_COMPLETED_KEYS = setOf("tacklesmade")
    private val MEMBER_TACKLE_ATTEMPT_KEYS = setOf("tackleattempts")

    private fun extractTackleSuccessRate(playerNode: JsonElement): Int? {
        if (findInt(playerNode, MEMBER_MATCH_KEYS) == 0) return null
        val attemptsValue = findStringValue(playerNode, MEMBER_TACKLE_ATTEMPT_KEYS)
        if (attemptsValue != null) {
            return calculateTackleSuccessRate(
                findInt(playerNode, MEMBER_TACKLE_COMPLETED_KEYS),
                attemptsValue.toIntOrNull(),
            )
        }
        return findStringValue(playerNode, MEMBER_TACKLE_SUCCESS_RATE_KEYS)
            ?.toDoubleOrNull()
            ?.takeIf { it.isFinite() && it in 0.0..100.0 }
            ?.roundToInt()
    }

    private val GOALKEEPER_CODES = setOf("GK", "GK1", "TW")
    private val DEFENDER_CODES = setOf("CB", "LCB", "RCB", "LB", "RB", "LWB", "RWB", "SW", "DEF")
    private val MIDFIELDER_CODES = setOf("CDM", "CM", "LCM", "RCM", "CAM", "LAM", "RAM", "LM", "RM", "MID")
    private val STRIKER_CODES = setOf("ST", "CF", "LF", "RF", "LW", "RW", "LS", "RS", "ATT", "FWD", "FW")

    private val GOALKEEPER_NUMERIC_CODES = setOf("0")
    private val DEFENDER_NUMERIC_CODES = setOf("1", "2", "3", "4", "5", "6", "7", "8")
    private val MIDFIELDER_NUMERIC_CODES = setOf("9", "10", "11", "12", "13", "14", "15", "16", "17", "18", "19")
    private val STRIKER_NUMERIC_CODES = setOf("20", "21", "22", "23", "24", "25", "26", "27")

    private val MATCH_CLUB_KEYS = setOf("clubs", "club", "clubstats", "teamstats")
    private val MATCH_GOAL_KEYS = setOf("goals", "goalsscored", "score", "teamscore", "clubgoals")
    private val MATCH_TIME_KEYS = setOf("timestamp", "matchtime", "matchtimestamp", "utctime", "time")

    private val IGNORED_NAMES = setOf("otis pro club")

    private fun extractPassSuccessRate(playerNode: JsonElement): Int {
        val directRate = findInt(playerNode, MEMBER_PASS_SUCCESS_RATE_KEYS)
        if (directRate != null) return directRate.coerceIn(0, 100)

        val completed = findInt(playerNode, MEMBER_PASS_COMPLETED_KEYS)
        val attempted = findInt(playerNode, MEMBER_PASS_ATTEMPT_KEYS)
        if (completed != null && attempted != null && attempted > 0) {
            return ((completed.toDouble() / attempted.toDouble()) * 100).roundToInt().coerceIn(0, 100)
        }
        return 0
    }
}
