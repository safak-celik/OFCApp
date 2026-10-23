package com.example.ofcapp.data.repository.clubstats

import com.example.ofcapp.domain.model.clubstats.ClubDivision
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class ClubStatsParserTest {
    @Test
    fun readsCurrentDivisionForTheExactClubInsteadOfTheFirstSearchResultOrBestDivision() {
        val json = """
            [
              {"clubId":"999","wins":20,"currentDivision":"1"},
              {"clubId":100,"currentDivision":"4","bestDivision":"1"}
            ]
        """.trimIndent()
        assertEquals(ClubDivision.DIVISION_3, ClubStatsParser.parseCurrentDivision(json, "100"))
        assertNull(ClubStatsParser.parseCurrentDivision(json, "200"))
    }

    @Test
    fun mapsEaDivisionIdsToEliteAndDivisionsOneThroughFive() {
        val divisions = listOf(
            ClubDivision.ELITE,
            ClubDivision.DIVISION_1,
            ClubDivision.DIVISION_2,
            ClubDivision.DIVISION_3,
            ClubDivision.DIVISION_4,
            ClubDivision.DIVISION_5,
        )
        divisions.forEachIndexed { index, expected ->
            val id = index + 1
            assertEquals(expected, ClubStatsParser.parseCurrentDivision("""[{"clubId":"100","currentDivision":"$id"}]""", "100"))
            assertEquals(expected, ClubStatsParser.parseCurrentDivision("""{"100":{"currentDivision":$id}}""", "100"))
            assertEquals(if (index == 0) null else index, expected.number)
        }
    }

    @Test
    fun missingUnknownAndInvalidCurrentDivisionsStayUnavailable() {
        listOf("null", "0", "-1", "7", "\"invalid\"", "2.5").forEach { value ->
            assertNull(ClubStatsParser.parseCurrentDivision("""[{"clubId":"100","currentDivision":$value,"bestDivision":1}]""", "100"))
        }
        assertNull(ClubStatsParser.parseCurrentDivision("""[{"clubId":"100","bestDivision":1}]""", "100"))
        assertNull(ClubStatsParser.parseCurrentDivision("""[{"clubId":"100","clubInfo":{"currentDivision":1}}]""", "100"))
    }

    @Test
    fun readsOpponentAndTimeWithScoresFromOurClubsPerspective() {
        listOf(true, false).forEach { ownClubFirst ->
            val result = parse(match(ownClubFirst = ownClubFirst)).single()

            assertEquals("match-1", result.matchId)
            assertEquals("200", result.opponentClubId)
            assertEquals("Opponent FC", result.opponentName)
            assertEquals("3:1", result.score)
            assertEquals(Instant.parse("2026-10-23T19:15:00Z"), result.playedAt)
        }
    }

    @Test
    fun sortsNewestFirstLimitsResultsAndDeduplicatesByMatchIdNotScore() {
        val timestamp = Instant.parse("2026-10-23T19:15:00Z").epochSeconds
        val older = match(id = "older", timestamp = (timestamp - 3600).toString())
        val latest = match(id = "latest", timestamp = timestamp.toString())
        val sameScoreAndTime = match(id = "different-match", timestamp = timestamp.toString())

        val results = ClubStatsParser.parseRecentResults(
            JsonArray(listOf(older, latest, latest, sameScoreAndTime)).toString(),
            clubId = "100",
            maxResults = 2,
        )

        assertEquals(listOf("latest", "different-match"), results.map { it.matchId })
    }

    @Test
    fun missingMetadataDoesNotDiscardTheScoreOrInventADate() {
        val result = parse(match(name = null, timestamp = null, id = null)).single()

        assertNull(result.opponentName)
        assertNull(result.playedAt)
        assertNull(result.matchId)
        assertEquals("200", result.opponentClubId)
        assertEquals("3:1", result.score)
    }

    @Test
    fun acceptsNumericApiIdsAndTimestamps() {
        val timestamp = Instant.parse("2026-10-23T19:15:00Z").epochSeconds
        val match = JsonObject(
            match().toMutableMap().apply {
                put("matchId", JsonPrimitive(12345))
                put("timestamp", JsonPrimitive(timestamp))
            },
        )
        val result = parse(match).single()

        assertEquals("12345", result.matchId)
        assertEquals(timestamp, result.playedAt?.epochSeconds)
    }

    @Test
    fun doesNotUseUnrelatedNestedTimestampsAsTheMatchDate() {
        val match = buildJsonObject {
            match(timestamp = null).forEach { (key, value) -> put(key, value) }
            putJsonObject("players") {
                put("timestamp", 1234567890)
            }
        }
        assertNull(parse(match).single().playedAt)
    }

    @Test
    fun invalidTimestampsAndBlankNamesAreMarkedUnavailable() {
        listOf("invalid", "0", "-1", Long.MAX_VALUE.toString(), "1792782900000").forEach { timestamp ->
            val result = parse(match(name = "   ", timestamp = timestamp)).single()
            assertNull(result.playedAt)
            assertNull(result.opponentName)
        }
    }

    @Test
    fun keepsDistinctMatchesWithoutIdsAndSortsMissingTimesLast() {
        val results = parse(
            match(id = null, timestamp = null),
            match(id = null),
            match(id = null),
        )

        assertEquals(3, results.size)
        assertTrue(results.first().playedAt != null)
        assertNull(results.last().playedAt)
    }

    @Test
    fun ignoresMatchesWithoutOurClubOrWithoutAScore() {
        val foreignMatch = match(ownClubId = "999")
        val incompleteMatch = buildJsonObject {
            putJsonObject("clubs") {
                putJsonObject("100") { put("goals", 3) }
                putJsonObject("200") { putJsonObject("details") { put("name", "Opponent FC") } }
            }
        }
        assertTrue(parse(foreignMatch, incompleteMatch).isEmpty())
    }

    private fun parse(vararg matches: JsonObject) = ClubStatsParser.parseRecentResults(JsonArray(matches.toList()).toString(), clubId = "100")

    private fun match(
        id: String? = "match-1",
        name: String? = " Opponent FC ",
        timestamp: String? = Instant.parse("2026-10-23T19:15:00Z").epochSeconds.toString(),
        ownClubFirst: Boolean = true,
        ownClubId: String = "100",
    ): JsonObject = buildJsonObject {
        id?.let { put("matchId", it) }
        timestamp?.let { put("timestamp", it) }
        putJsonObject("clubs") {
            val ownClub = buildJsonObject {
                put("goals", "3")
                putJsonObject("details") { put("name", "Our FC") }
            }
            val opponent = buildJsonObject {
                put("goals", 1)
                name?.let { putJsonObject("details") { put("name", it) } }
            }
            if (ownClubFirst) put(ownClubId, ownClub)
            put("200", opponent)
            if (!ownClubFirst) put(ownClubId, ownClub)
        }
    }
}
