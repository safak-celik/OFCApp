package com.example.clubsrating.feature.clubstats.data.repository

import com.example.clubsrating.feature.clubstats.domain.model.ClubDivision
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchPlayerStats
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

class ClubStatsParserTest {
    @Test
    fun readsPlayoffSeasonsAndPreservesUnknownDivisions() {
        val seasons = ClubStatsParser.parsePlayoffSeasons(
            """[{"seasonId":"5","seasonName":"CLUBS_LEAGUE_SEASON_04","bestDivision":"3"},
                {"seasonId":3,"seasonName":"CLUBS_LEAGUE_SEASON_02","bestDivision":1},
                {"seasonId":"2","seasonName":"TXT_WEEKLYF_NAME","bestDivision":99},
                {"seasonId":"7","bestDivision":null}]""",
        )
        assertEquals(listOf("4", "2", "C", "7"), seasons.map { it.season })
        assertEquals(listOf(ClubDivision.DIVISION_2, ClubDivision.ELITE, null, null), seasons.map { it.division })
        assertTrue(ClubStatsParser.parsePlayoffSeasons("[]").isEmpty())
        listOf("{}", "null", """[{"bestDivision":1}]""", "[null]").forEach { invalid ->
            assertFailsWith<IllegalArgumentException> { ClubStatsParser.parsePlayoffSeasons(invalid) }
        }
    }

    @Test
    fun readsGoalBalanceFromTheSelectedClubsOverallStats() {
        val stats = ClubStatsParser.parse(
            """{"999":{"goals":"99","goalsAgainst":"88"},"100":{"wins":"2","goals":"0","goalsAgainst":3}}""",
            "100",
            "Our Club",
        )

        assertEquals(0, stats.goalsScored)
        assertEquals(3, stats.goalsConceded)
    }

    @Test
    fun missingOrInvalidGoalsDoNotBecomeZero() {
        val stats = ClubStatsParser.parse(
            """{"100":{"wins":2,"goals":"invalid","goalsAgainst":-1}}""",
            "100",
            "Our Club",
        )

        assertNull(stats.goalsScored)
        assertNull(stats.goalsConceded)
    }

    @Test
    fun readsCurrentDivisionForTheExactClubInsteadOfTheFirstSearchResultOrBestDivision() {
        val json = """
            [
              {"clubId":"999","wins":20,"currentDivision":"1"},
              {"clubId":100,"currentDivision":"4","bestDivision":"1"}
            ]
        """.trimIndent()
        assertEquals(ClubDivision.DIVISION_3, ClubStatsParser.parseCurrentDivision(json, "100"))
        assertEquals(ClubDivision.ELITE, ClubStatsParser.parseBestDivision(json, "100"))
        assertNull(ClubStatsParser.parseCurrentDivision(json, "200"))
        assertNull(ClubStatsParser.parseBestDivision(json, "200"))
    }

    @Test
    fun readsOnlyTopHundredRanksForTheExactClub() {
        val json = """[{"clubId":"999","rank":"1"},{"clubId":"100","rank":"100"}]"""

        assertEquals(100, ClubStatsParser.parseTopHundredRank(json, "100"))
        assertEquals(1, ClubStatsParser.parseTopHundredRank(json, "999"))
        assertNull(ClubStatsParser.parseTopHundredRank(json, "200"))
        assertNull(ClubStatsParser.parseTopHundredRank("""[{"clubId":"100","rank":"101"}]""", "100"))
        assertNull(ClubStatsParser.parseTopHundredRank("""[{"clubId":"100","rank":"invalid"}]""", "100"))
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
            assertEquals(expected, ClubStatsParser.parseBestDivision("""{"100":{"bestDivision":"$id"}}""", "100"))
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
        listOf("null", "0", "-1", "7", "\"invalid\"", "2.5").forEach { value ->
            assertNull(ClubStatsParser.parseBestDivision("""[{"clubId":"100","bestDivision":$value}]""", "100"))
        }
        assertNull(ClubStatsParser.parseBestDivision("""[{"clubId":"100","currentDivision":1}]""", "100"))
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
    fun readsBothTeamsAndPlayersWithoutReplacingMissingValuesWithZero() {
        val match = buildJsonObject {
            match().forEach { (key, value) -> put(key, value) }
            putJsonObject("aggregate") {
                putJsonObject("100") {
                    put("shots", "9")
                    put("passesmade", 105)
                    put("passattempts", "119")
                }
                putJsonObject("200") {
                    put("shots", 4)
                    put("passesmade", "invalid")
                }
            }
            putJsonObject("players") {
                putJsonObject("100") {
                    putJsonObject("player-2") {
                        put("playername", "Keeper")
                        put("rating", "6.3")
                        put("saves", 3)
                    }
                    putJsonObject("player-1") {
                        put("playername", "Captain")
                        put("pos", "midfielder")
                        put("secondsPlayed", "3771")
                        put("rating", "8.40")
                        put("goals", "1")
                        put("mom", "1")
                        put("passesmade", "23")
                        put("passattempts", "26")
                        put("tacklesmade", "2")
                        put("tackleattempts", 3)
                    }
                }
                putJsonObject("200") {
                    putJsonObject("player-3") {
                        put("playername", "Rival")
                        put("rating", "7.1")
                        put("redcards", "1")
                        put("tacklesmade", 0)
                        put("tackleattempts", "4")
                    }
                }
            }
        }

        val details = ClubStatsParser.parseRecentResults(JsonArray(listOf(match)).toString(), "100").single().details!!
        assertEquals(9, details.ourTeam?.shots)
        assertEquals(105, details.ourTeam?.passesMade)
        assertEquals(4, details.opponentTeam?.shots)
        assertNull(details.opponentTeam?.passesMade)
        assertEquals(listOf("Captain", "Keeper"), details.ourPlayers.map { it.name })
        assertEquals(8.4, details.ourPlayers.first().rating)
        assertEquals(3771, details.ourPlayers.first().secondsPlayed)
        assertTrue(details.ourPlayers.first().isManOfTheMatch)
        assertEquals(23, details.ourPlayers.first().passesMade)
        assertEquals(2, details.ourPlayers.first().tacklesMade)
        assertEquals(3, details.ourPlayers.first().tackleAttempts)
        assertEquals(67, details.ourPlayers.first().tackleSuccessRate)
        assertNull(details.ourPlayers.last().tackleSuccessRate)
        assertNull(details.ourPlayers.first().shots)
        assertEquals(3, details.ourPlayers.last().saves)
        assertEquals("Rival", details.opponentPlayers.single().name)
        assertEquals(1, details.opponentPlayers.single().redCards)
        assertEquals(0, details.opponentPlayers.single().tackleSuccessRate)
    }

    @Test
    fun readsMemberTackleRatesForIndividualAndAllPlayerStats() {
        val json = """{"members":[
            {"name":"Alex","gamesPlayed":"10","tackleSuccessRate":"67"},
            {"name":"Sam","gamesPlayed":5,"tackleSuccessRate":0},
            {"name":"Absent","gamesPlayed":0,"tackleSuccessRate":0},
            {"name":"Missing","gamesPlayed":5},
            {"name":"Invalid","gamesPlayed":5,"tackleSuccessRate":101}
        ]}"""

        assertEquals(listOf(67, 0, null, null, null), ClubStatsParser.parseAllPlayerStats(json).map { it.tackleSuccessRate })
        assertEquals(67, ClubStatsParser.parsePlayerStats(json, "alex")?.tackleSuccessRate)
        assertEquals(0, ClubStatsParser.parsePlayerStats(json, "Sam")?.tackleSuccessRate)
        assertNull(ClubStatsParser.parsePlayerStats(json, "Absent")?.tackleSuccessRate)
        assertNull(ClubStatsParser.parsePlayerStats(json, "Missing")?.tackleSuccessRate)
    }

    @Test
    fun calculatesMemberTackleRateFromCountsWithoutMaskingInvalidAttempts() {
        val json = """{"members":[
            {"name":"Alex","gamesPlayed":5,"tacklesmade":"2","tackleattempts":"3"},
            {"name":"Zero","gamesPlayed":5,"tacklesMade":0,"tackleAttempts":4},
            {"name":"NoAttempts","gamesPlayed":5,"tacklesMade":0,"tackleAttempts":0,"tackleSuccessRate":0},
            {"name":"Invalid","gamesPlayed":5,"tacklesMade":4,"tackleAttempts":3,"tackleSuccessRate":100},
            {"name":"Malformed","gamesPlayed":5,"tacklesMade":2,"tackleAttempts":"invalid","tackleSuccessRate":50}
        ]}"""

        assertEquals(listOf(67, 0, null, null, null), ClubStatsParser.parseAllPlayerStats(json).map { it.tackleSuccessRate })
        assertEquals(67, ClubStatsParser.parsePlayerStats(json, "Alex")?.tackleSuccessRate)
        assertNull(ClubStatsParser.parsePlayerStats(json, "NoAttempts")?.tackleSuccessRate)
    }

    @Test
    fun invalidMemberRatesAndHtmlFallbackLeaveTacklingUnavailable() {
        listOf("null", "\"invalid\"", "-1", "101", "\"NaN\"").forEach { value ->
            val json = """{"members":[{"name":"Alex","gamesPlayed":1,"tackleSuccessRate":$value}]}"""
            assertNull(ClubStatsParser.parsePlayerStats(json, "Alex")?.tackleSuccessRate)
            assertNull(ClubStatsParser.parseAllPlayerStats(json).single().tackleSuccessRate)
        }
        assertNull(
            ClubStatsParser.parsePlayerStatsFromHtml(
                "<tr><td>Alex</td><td>10</td><td>2</td><td>3</td><td>80</td></tr>",
                "Alex",
            )?.tackleSuccessRate,
        )
    }

    @Test
    fun invalidMatchTacklesDoNotBecomeZero() {
        val rawMatch = buildJsonObject {
            match().forEach { (key, value) -> put(key, value) }
            putJsonObject("players") {
                putJsonObject("100") {
                    putJsonObject("invalid") {
                        put("playername", "Invalid")
                        put("tacklesmade", "invalid")
                        put("tackleattempts", -1)
                    }
                    putJsonObject("zero") {
                        put("playername", "Zero")
                        put("tacklesmade", 0)
                        put("tackleattempts", 0)
                    }
                }
            }
        }
        val players = requireNotNull(parse(rawMatch).single().details).ourPlayers
        assertTrue(players.all { it.tackleSuccessRate == null })
        assertNull(players.first().tacklesMade)
        assertNull(players.first().tackleAttempts)
    }

    @Test
    fun matchWithoutPlayerOrTeamStatsHasNoDetails() {
        assertNull(parse(match()).single().details)
    }

    @Test
    fun sumsInterceptionsAcrossAllFourEventBucketsAndIgnoresOtherIds() {
        val player = interceptionPlayer(eventBuckets("0:2,6:1,215:20", "6:2", " 6 : 3 ", "6:4,16:50,160:9"))
        assertEquals(10, player.interceptions)
        assertEquals(1, player.goals)
        assertEquals("Player", player.name)
        assertEquals(3, interceptionPlayer(eventBuckets("6:1,6:2", "", "", "")).interceptions)
    }

    @Test
    fun sparseValidEventsAndExplicitZeroProduceZeroInterceptions() {
        assertEquals(0, interceptionPlayer(eventBuckets("215:20,216:5", "", "", "")).interceptions)
        assertEquals(0, interceptionPlayer(eventBuckets("6:0", "", "", "")).interceptions)
    }

    @Test
    fun missingEmptyAndNonStringEventBucketsStayUnavailable() {
        assertNull(interceptionPlayer(eventBuckets()).interceptions)
        assertNull(interceptionPlayer(eventBuckets("", "", "", "")).interceptions)
        assertNull(interceptionPlayer(eventBuckets("6:2", "", "")).interceptions)
        listOf(JsonNull, JsonPrimitive(0), JsonObject(emptyMap())).forEach { invalidBucket ->
            val buckets = eventBuckets("6:2", "", "", "").toMutableMap()
            buckets["match_event_aggregate_3"] = invalidBucket
            assertNull(interceptionPlayer(JsonObject(buckets)).interceptions)
        }
    }

    @Test
    fun malformedNegativeAndOverflowingEventsDoNotInventCountsOrDiscardPlayerStats() {
        listOf(
            "6:invalid",
            "6:-1",
            "6:2147483648",
            "6:1:2",
            "6",
            "-6:1",
            "6:1,",
            "6:2,215:invalid",
        ).forEach { invalid ->
            val player = interceptionPlayer(eventBuckets(invalid, "", "", ""))
            assertNull(player.interceptions, invalid)
            assertEquals(1, player.goals)
        }
        assertNull(interceptionPlayer(eventBuckets("6:2147483647", "6:1", "", "")).interceptions)
    }

    private fun eventBuckets(vararg values: String): JsonObject = buildJsonObject {
        values.forEachIndexed { index, value -> put("match_event_aggregate_$index", value) }
    }

    private fun interceptionPlayer(events: JsonObject): ClubMatchPlayerStats {
        val rawMatch = buildJsonObject {
            match().forEach { (key, value) -> put(key, value) }
            putJsonObject("players") {
                putJsonObject("100") {
                    putJsonObject("player") {
                        put("playername", "Player")
                        put("goals", "1")
                        events.forEach { (key, value) -> put(key, value) }
                    }
                }
            }
        }
        return requireNotNull(parse(rawMatch).single().details).ourPlayers.single()
    }

    @Test
    fun oneSidedAggregateDoesNotOfferAnEmptyComparison() {
        val match = buildJsonObject {
            match().forEach { (key, value) -> put(key, value) }
            putJsonObject("aggregate") {
                putJsonObject("100") { put("shots", 9) }
            }
        }

        assertNull(parse(match).single().details)
    }

    @Test
    fun successfulPassesAreComparableWithoutAttemptCountsOrShots() {
        val match = buildJsonObject {
            match().forEach { (key, value) -> put(key, value) }
            putJsonObject("aggregate") {
                putJsonObject("100") { put("passesmade", "105") }
                putJsonObject("200") { put("passesmade", 80) }
            }
        }

        val details = requireNotNull(parse(match).single().details)
        assertEquals(true, details.hasComparableTeamStats)
        assertEquals(105, details.ourTeam?.passesMade)
        assertEquals(80, details.opponentTeam?.passesMade)
    }

    @Test
    fun tackleOnlyMatchesHaveNoVisibleStats() {
        val match = buildJsonObject {
            match().forEach { (key, value) -> put(key, value) }
            putJsonObject("aggregate") {
                putJsonObject("100") { put("tacklesmade", 6) }
                putJsonObject("200") { put("tacklesmade", 8) }
            }
        }

        assertNull(parse(match).single().details)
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
