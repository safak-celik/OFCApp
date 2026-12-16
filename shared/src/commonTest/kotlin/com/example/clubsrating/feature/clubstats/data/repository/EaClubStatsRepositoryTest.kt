package com.example.clubsrating.feature.clubstats.data.repository

import com.example.clubsrating.config.ActiveClub
import com.example.clubsrating.config.ClubCatalog
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.feature.clubstats.domain.model.ClubDivision
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant

class EaClubStatsRepositoryTest {
    private val external = ClubDefinition("external", "900", "common-gen4", "External FC")

    @Test
    fun playoffHistoryReportsFailuresSeparatelyFromAnEmptyHistoryAndRetries() = runTest {
        var blocked = true
        val client = HttpClient(
            MockEngine { request ->
                when {
                    request.url.encodedPath.endsWith("/overallStats") -> respond("""{"900":{"wins":4}}""")
                    request.url.encodedPath.endsWith("/playoffAchievements") && blocked -> respond("Blocked", HttpStatusCode.Forbidden)
                    else -> respond("[]")
                }
            },
        )
        try {
            val repository = EaClubStatsRepository(client)
            val failed = repository.loadStats(external).getOrThrow()
            assertEquals(4, failed.wins)
            assertNull(failed.playoffSeasons)
            assertTrue(failed.playoffSeasonsError.orEmpty().contains("403"))
            blocked = false
            val empty = repository.loadStats(external).getOrThrow()
            assertEquals(emptyList(), empty.playoffSeasons)
            assertNull(empty.playoffSeasonsError)
        } finally {
            client.close()
        }
    }

    @Test
    fun recentMatchLimitDefaultsToFiveButSupportsTenThroughTheDomainAdapter() = runTest {
        val payload = (1..12).joinToString(prefix = "[", postfix = "]") { index ->
            """{"matchId":"m$index","timestamp":${1760000000 + index},"clubs":{"900":{"goals":1},"100":{"goals":0}}}"""
        }
        val engine = MockEngine { respond(payload) }
        val client = HttpClient(engine)
        try {
            val data = EaClubStatsRepository(client)
            assertEquals(5, data.loadRecentResults(external).getOrThrow().size)
            val domain = ClubStatsRepositoryAdapter(data)
            val matches = domain.loadRecentResults(external, ProClubMatchType.LEAGUE, maxResults = 10).getOrThrow()
            assertEquals((12 downTo 3).map { "m$it" }, matches.map { it.matchId })
            assertTrue(domain.loadRecentResults(external, maxResults = 0).isFailure)
            assertEquals(1, engine.requestHistory.size)
        } finally {
            client.close()
        }
    }

    @Test
    fun playerNamesUseTheRequestedClubAndReportBlockedRequests() = runTest {
        val engine = MockEngine { request ->
            if (request.url.parameters["clubId"] == external.eaClubId) {
                respond("""{"members":[{"name":"Alex"},{"name":"Sam"}]}""")
            } else {
                respond("Blocked", HttpStatusCode.Forbidden)
            }
        }
        val client = HttpClient(engine)
        try {
            val repository = EaClubStatsRepository(client)
            assertEquals(listOf("Alex", "Sam"), repository.loadPlayerNames(external).getOrThrow())
            assertEquals(external.platform, engine.requestHistory.first().url.parameters["platform"])
            val blocked = repository.loadPlayerNames(external.copy(eaClubId = "other"))
            assertTrue(blocked.isFailure)
            assertTrue(blocked.exceptionOrNull()?.message.orEmpty().contains("403"))
        } finally {
            client.close()
        }
    }

    @Test
    fun searchSummaryLoadsOverallStatsDivisionsAndLatestMatchForTheSelectedClub() = runTest {
        val engine = MockEngine { request ->
            respond(
                when {
                    request.url.encodedPath.endsWith("/overallStats") -> """{"900":{"wins":2,"ties":1,"losses":1}}"""
                    request.url.encodedPath.endsWith("/currentSeasonLeaderboard/search") ->
                        """[{"clubId":"999","currentDivision":"1"},{"clubId":"900","currentDivision":"3"}]"""
                    request.url.encodedPath.endsWith("/playoffAchievements") ->
                        """[{"seasonId":"3","bestDivision":"4"},{"seasonId":"2","bestDivision":"2"},{"seasonId":"1","bestDivision":"3"}]"""
                    request.url.encodedPath.endsWith("/currentSeasonLeaderboard") ->
                        """[{"clubId":"900","rank":"42"}]"""
                    request.url.encodedPath.endsWith("/allTimeLeaderboard") ->
                        """[{"clubId":"900","rank":"79"}]"""
                    request.url.encodedPath.endsWith("/matches") ->
                        when (request.url.parameters["matchType"]) {
                            "leagueMatch" -> """[{"matchId":"league","timestamp":1760000000,"clubs":{"900":{"goals":1},"100":{"goals":0}}}]"""
                            "playoffMatch" -> """[{"matchId":"playoff","timestamp":1760000100,"clubs":{"900":{"goals":2},"100":{"goals":0}}}]"""
                            else -> """[{"matchId":"friendly","timestamp":1759999900,"clubs":{"900":{"goals":3},"100":{"goals":1}}}]"""
                        }
                    else -> error("Search summary must not fetch ${request.url}")
                },
            )
        }
        val client = HttpClient(engine)
        try {
            val summary = EaClubStatsRepository(client).loadClubSummary(external).getOrThrow()
            assertEquals(50, summary.winRatePercent)
            assertEquals(ClubDivision.DIVISION_2, summary.currentDivision)
            assertEquals(ClubDivision.DIVISION_1, summary.bestDivision)
            assertEquals(42, summary.leaderboardRank)
            assertEquals(Instant.fromEpochSeconds(1760000100), summary.lastActivityAt)
            assertTrue(summary.errors.isEmpty())
            assertEquals(8, engine.requestHistory.size)
            engine.requestHistory.forEach { request ->
                assertEquals(external.platform, request.url.parameters["platform"])
                when {
                    request.url.encodedPath.endsWith("/overallStats") ||
                        request.url.encodedPath.endsWith("/matches") ->
                        assertEquals(external.eaClubId, request.url.parameters["clubIds"])
                    request.url.encodedPath.endsWith("/playoffAchievements") ->
                        assertEquals(external.eaClubId, request.url.parameters["clubId"])
                    request.url.encodedPath.endsWith("/currentSeasonLeaderboard") ||
                        request.url.encodedPath.endsWith("/allTimeLeaderboard") -> {
                        assertEquals(null, request.url.parameters["clubName"])
                        assertTrue(request.headers["Referer"].orEmpty().endsWith("/clubs/rankings"))
                    }
                    else -> assertEquals(external.displayName, request.url.parameters["clubName"])
                }
            }
        } finally {
            client.close()
        }
    }

    @Test
    fun searchSummaryRetainsAvailableMetricsAndReportsDivisionFailures() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                when {
                    request.url.encodedPath.endsWith("/overallStats") -> respond("""{"900":{"wins":0,"ties":0,"losses":0}}""")
                    request.url.encodedPath.endsWith("/currentSeasonLeaderboard/search") -> respond("Blocked", HttpStatusCode.Forbidden)
                    request.url.encodedPath.endsWith("/playoffAchievements") ->
                        respond("""[{"seasonId":"2","bestDivision":"2"}]""")
                    request.url.encodedPath.endsWith("/currentSeasonLeaderboard") -> respond("[]")
                    request.url.encodedPath.endsWith("/allTimeLeaderboard") -> respond("""[{"clubId":"900","rank":"79"}]""")
                    request.url.encodedPath.endsWith("/matches") -> respond("[]")
                    else -> error("Unexpected endpoint: ${request.url}")
                }
            },
        )
        try {
            val summary = EaClubStatsRepository(client).loadClubSummary(external).getOrThrow()
            assertNull(summary.winRatePercent)
            assertNull(summary.currentDivision)
            assertEquals(ClubDivision.DIVISION_1, summary.bestDivision)
            assertEquals(79, summary.leaderboardRank)
            assertEquals(1, summary.errors.size)
            assertTrue(summary.errors.single().contains("403"))
        } finally {
            client.close()
        }
    }

    @Test
    fun searchSummaryDoesNotUseAllTimeDivisionWhenPlayoffHistoryIsEmptyOrUnavailable() = runTest {
        listOf(
            HttpStatusCode.OK to "[]",
            HttpStatusCode.OK to """[{"seasonId":"1","bestDivision":"99"}]""",
            HttpStatusCode.Forbidden to "Blocked",
        ).forEach { (status, payload) ->
            val engine = MockEngine { request ->
                when {
                    request.url.encodedPath.endsWith("/overallStats") -> respond("""{"900":{"wins":1}}""")
                    request.url.encodedPath.endsWith("/currentSeasonLeaderboard/search") ->
                        respond("""[{"clubId":"900","currentDivision":"3"}]""")
                    request.url.encodedPath.endsWith("/playoffAchievements") -> respond(payload, status)
                    else -> respond("[]")
                }
            }
            val client = HttpClient(engine)
            try {
                val summary = EaClubStatsRepository(client).loadClubSummary(external).getOrThrow()
                assertEquals(ClubDivision.DIVISION_2, summary.currentDivision)
                assertNull(summary.bestDivision)
                assertEquals(status == HttpStatusCode.Forbidden, summary.errors.isNotEmpty())
                assertTrue(engine.requestHistory.none { it.url.encodedPath.endsWith("/allTimeLeaderboard/search") })
            } finally {
                client.close()
            }
        }
    }

    @Test
    fun searchSummaryReportsFailureWhenNoMetricsCanBeLoaded() = runTest {
        val client = HttpClient(MockEngine { respond("Blocked", HttpStatusCode.Forbidden) })
        try {
            val result = EaClubStatsRepository(client).loadClubSummary(external)
            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("403"))
        } finally {
            client.close()
        }
    }

    @Test
    fun secondaryStatsRequestsRunConcurrentlyAfterOverallStats() = runBlocking {
        val allSecondaryStarted = CompletableDeferred<Unit>()
        var secondaryRequests = 0
        // The mock engine answers the requests on several threads.
        val requestCounterMutex = Mutex()
        val client = HttpClient(
            MockEngine { request ->
                if (request.url.encodedPath.endsWith("/overallStats")) {
                    respond("""{"900":{"wins":4}}""")
                } else {
                    requestCounterMutex.withLock {
                        secondaryRequests++
                        if (secondaryRequests == 7) allSecondaryStarted.complete(Unit)
                    }
                    allSecondaryStarted.await()
                    respond("[]")
                }
            },
        )
        try {
            val stats = withTimeout(5_000.milliseconds) { EaClubStatsRepository(client).loadStats(external).getOrThrow() }
            assertEquals(4, stats.wins)
            assertEquals(7, requestCounterMutex.withLock { secondaryRequests })
        } finally {
            client.close()
        }
    }

    @Test
    fun everyDetailsRequestUsesTheExplicitClubAndPlatformWithoutMutatingGlobalContext() = runTest {
        val original = ActiveClub.current
        val catalog = ClubCatalog.all.toList()
        val engine = MockEngine { request ->
            respond(
                when {
                    request.url.encodedPath.endsWith("/overallStats") ->
                        """{"900":{"wins":4,"ties":1,"losses":2,"goals":"18","goalsAgainst":"9"}}"""
                    request.url.encodedPath.endsWith("/members/stats") -> """[{"name":"Scorer","goals":7,"assists":3,"gamesPlayed":7}]"""
                    request.url.encodedPath.endsWith("/matches") ->
                        """[{"matchId":"external-match","clubs":{"900":{"goals":3},"100":{"goals":1,"details":{"name":"Opponent"}}}}]"""
                    request.url.encodedPath.endsWith("/currentSeasonLeaderboard/search") ->
                        """[{"clubId":"100","currentDivision":"1"},{"clubId":"900","currentDivision":"3","bestDivision":"3"}]"""
                    request.url.encodedPath.endsWith("/allTimeLeaderboard/search") ->
                        """[{"clubId":"100","bestDivision":"2"},{"clubId":"900","bestDivision":"1"}]"""
                    request.url.encodedPath.endsWith("/currentSeasonLeaderboard") ->
                        """[{"clubId":"900","rank":"42"}]"""
                    request.url.encodedPath.endsWith("/allTimeLeaderboard") ->
                        """[{"clubId":"900","rank":"79"}]"""
                    request.url.encodedPath.endsWith("/playoffAchievements") ->
                        """[{"seasonId":"3","seasonName":"CLUBS_LEAGUE_SEASON_02","bestDivision":"1"},{"seasonId":2,"seasonName":"CLUBS_LEAGUE_SEASON_01","bestDivision":3}]"""
                    else -> error("Unexpected endpoint: ${request.url}")
                },
            )
        }
        val client = HttpClient(engine)
        try {
            val result = EaClubStatsRepository(client).loadStats(external, ProClubMatchType.FRIENDLIES).getOrThrow()
            assertEquals("External FC", result.clubName)
            assertEquals(4, result.wins)
            assertEquals(18, result.goalsScored)
            assertEquals(9, result.goalsConceded)
            assertEquals("Scorer", result.playerStats.single().playerName)
            assertEquals("3:1", result.recentResults.single().score)
            assertEquals("Opponent", result.recentResults.single().opponentName)
            assertFalse(result.playerStatsUnavailable)
            assertNull(result.recentResultsError)
            assertEquals(ClubDivision.DIVISION_2, result.currentDivision)
            assertEquals(42, result.leaderboardRank)
            assertEquals(ClubDivision.ELITE, result.bestDivision)
            assertEquals(listOf("2", "1"), result.playoffSeasons?.map { it.season })
            assertEquals(listOf(ClubDivision.ELITE, ClubDivision.DIVISION_2), result.playoffSeasons?.map { it.division })
            assertNull(result.playoffSeasonsError)
            assertNull(result.currentDivisionError)
            assertNull(result.bestDivisionError)
            assertEquals(8, engine.requestHistory.size)
            engine.requestHistory.forEach { request ->
                assertEquals(external.platform, request.url.parameters["platform"])
                if (request.url.encodedPath.endsWith("/search")) {
                    assertEquals(external.displayName, request.url.parameters["clubName"])
                } else if (!request.url.encodedPath.endsWith("/currentSeasonLeaderboard") &&
                    !request.url.encodedPath.endsWith("/allTimeLeaderboard")
                ) {
                    assertEquals(external.eaClubId, request.url.parameters["clubIds"] ?: request.url.parameters["clubId"])
                }
                val referrer = assertNotNull(request.headers["Referer"])
                if (request.url.encodedPath.endsWith("/currentSeasonLeaderboard") ||
                    request.url.encodedPath.endsWith("/allTimeLeaderboard")
                ) {
                    assertTrue(referrer.endsWith("/clubs/rankings"))
                } else {
                    assertTrue(referrer.contains("clubId=900&platform=common-gen4"))
                }
            }
            assertEquals("friendlyMatch", engine.requestHistory.single { it.url.encodedPath.endsWith("/matches") }.url.parameters["matchType"])
            assertEquals(original, ActiveClub.current)
            assertEquals(catalog, ClubCatalog.all)
        } finally {
            client.close()
        }
    }

    @Test
    fun fallsBackToTheAllTimeTopHundredRankWhenTheClubIsNotRankedThisSeason() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                when {
                    request.url.encodedPath.endsWith("/overallStats") -> respond("""{"900":{"wins":1}}""")
                    request.url.encodedPath.endsWith("/members/stats") -> respond("[]")
                    request.url.encodedPath.endsWith("/matches") -> respond("[]")
                    request.url.encodedPath.endsWith("/currentSeasonLeaderboard/search") ->
                        respond("""[{"clubId":"900","currentDivision":"3"}]""")
                    request.url.encodedPath.endsWith("/allTimeLeaderboard/search") ->
                        respond("""[{"clubId":"900","bestDivision":"1"}]""")
                    request.url.encodedPath.endsWith("/currentSeasonLeaderboard") -> respond("[]")
                    request.url.encodedPath.endsWith("/allTimeLeaderboard") ->
                        respond("""[{"clubId":"900","rank":"79"}]""")
                    request.url.encodedPath.endsWith("/playoffAchievements") -> respond("[]")
                    else -> error("Unexpected endpoint: ${request.url}")
                }
            },
        )
        try {
            val stats = EaClubStatsRepository(client).loadStats(external).getOrThrow()

            assertEquals(79, stats.leaderboardRank)
            assertEquals(ClubDivision.ELITE, stats.bestDivision)
        } finally {
            client.close()
        }
    }

    @Test
    fun currentSeasonAndHistoricalBestAreReadIndependentlyForObservedClubs() = runTest {
        val clubs = listOf(
            ClubDefinition("b4ngerz", "951257", "common-gen5", "Club B4ngerz 73") to 3,
            ClubDefinition("otis", "111655", "common-gen5", "Otis Pro Club") to 4,
        )
        clubs.forEach { (club, historicalBestDivision) ->
            val engine = MockEngine { request ->
                respond(
                    when {
                        request.url.encodedPath.endsWith("/overallStats") -> """{"${club.eaClubId}":{"wins":3}}"""
                        request.url.encodedPath.endsWith("/currentSeasonLeaderboard/search") ->
                            """[{"clubId":"${club.eaClubId}","currentDivision":"5","bestDivision":"5"}]"""
                        request.url.encodedPath.endsWith("/allTimeLeaderboard/search") ->
                            """[{"clubId":"999","bestDivision":"1"},{"clubId":"${club.eaClubId}","currentDivision":"6","bestDivision":"$historicalBestDivision"}]"""
                        else -> "[]"
                    },
                )
            }
            val client = HttpClient(engine)
            try {
                val stats = EaClubStatsRepository(client).loadStats(club).getOrThrow()
                assertEquals(ClubDivision.DIVISION_4, stats.currentDivision, club.displayName)
                assertEquals(ClubDivision.fromEaId(historicalBestDivision), stats.bestDivision, club.displayName)
                assertNull(stats.currentDivisionError)
                assertNull(stats.bestDivisionError)
                engine.requestHistory.filter { it.url.encodedPath.endsWith("/search") }.also { requests ->
                    assertEquals(2, requests.size)
                    requests.forEach { request ->
                        assertEquals(club.displayName, request.url.parameters["clubName"])
                        assertEquals(club.platform, request.url.parameters["platform"])
                    }
                }
            } finally {
                client.close()
            }
        }
    }

    @Test
    fun missingOrBlockedSeasonDataNeverFallsBackToAllTimeDivision() = runTest {
        listOf(HttpStatusCode.OK to "[]", HttpStatusCode.Forbidden to "Blocked").forEach { (status, payload) ->
            val engine = MockEngine { request ->
                when {
                    request.url.encodedPath.endsWith("/overallStats") -> respond("""{"900":{"wins":4}}""")
                    request.url.encodedPath.endsWith("/currentSeasonLeaderboard/search") -> respond(payload, status)
                    request.url.encodedPath.endsWith("/allTimeLeaderboard/search") ->
                        respond("""[{"clubId":"900","currentDivision":"6","bestDivision":"3"}]""")
                    else -> respond("[]")
                }
            }
            val client = HttpClient(engine)
            try {
                val stats = EaClubStatsRepository(client).loadStats(external).getOrThrow()
                assertNull(stats.currentDivision)
                assertEquals(ClubDivision.DIVISION_2, stats.bestDivision)
                assertNotNull(stats.currentDivisionError)
                assertNull(stats.bestDivisionError)
                assertEquals(4, stats.wins)
            } finally {
                client.close()
            }
        }
    }

    @Test
    fun missingOrBlockedHistoricalDataNeverFallsBackToSeasonBest() = runTest {
        listOf(HttpStatusCode.OK to "[]", HttpStatusCode.Forbidden to "Blocked").forEach { (status, payload) ->
            val client = HttpClient(
                MockEngine { request ->
                    when {
                        request.url.encodedPath.endsWith("/overallStats") -> respond("""{"900":{"wins":4}}""")
                        request.url.encodedPath.endsWith("/currentSeasonLeaderboard/search") ->
                            respond("""[{"clubId":"900","currentDivision":"5","bestDivision":"3"}]""")
                        request.url.encodedPath.endsWith("/allTimeLeaderboard/search") -> respond(payload, status)
                        else -> respond("[]")
                    }
                },
            )
            try {
                val stats = EaClubStatsRepository(client).loadStats(external).getOrThrow()
                assertEquals(ClubDivision.DIVISION_4, stats.currentDivision)
                assertNull(stats.currentDivisionError)
                assertNull(stats.bestDivision)
                assertNotNull(stats.bestDivisionError)
            } finally {
                client.close()
            }
        }
    }

    @Test
    fun missingDivisionFieldsDoNotHideTheOtherAvailableBadge() = runTest {
        listOf(
            ("""[{"clubId":"900","currentDivision":"4"}]""" to "[]") to (ClubDivision.DIVISION_3 to null),
            ("[]" to """[{"clubId":"900","bestDivision":"1"}]""") to (null to ClubDivision.ELITE),
        ).forEach { (payloads, expected) ->
            val client = HttpClient(
                MockEngine { request ->
                    respond(
                        when {
                            request.url.encodedPath.endsWith("/overallStats") -> """{"900":{"wins":4}}"""
                            request.url.encodedPath.endsWith("/currentSeasonLeaderboard/search") -> payloads.first
                            request.url.encodedPath.endsWith("/allTimeLeaderboard/search") -> payloads.second
                            else -> "[]"
                        },
                    )
                },
            )
            try {
                val stats = EaClubStatsRepository(client).loadStats(external).getOrThrow()
                assertEquals(expected.first, stats.currentDivision)
                assertEquals(expected.second, stats.bestDivision)
                assertEquals(expected.first == null, stats.currentDivisionError != null)
                assertEquals(expected.second == null, stats.bestDivisionError != null)
            } finally {
                client.close()
            }
        }
    }

    @Test
    fun defaultActiveClubLoadSnapshotsItsTargetBeforeAnyRequestSuspends() = runTest {
        val original = ActiveClub.current
        ActiveClub.setCurrent(external)
        val engine = MockEngine { request ->
            ActiveClub.setCurrent(external.copy(eaClubId = "other", platform = "nx"))
            respond(
                if (request.url.encodedPath.endsWith("/overallStats")) {
                    """{"900":{"wins":4,"ties":1,"losses":2}}"""
                } else {
                    "[]"
                },
            )
        }
        val client = HttpClient(engine)
        try {
            EaClubStatsRepository(client).loadStats().getOrThrow()
            assertEquals(8, engine.requestHistory.size)
            engine.requestHistory.forEach { request ->
                assertEquals(external.platform, request.url.parameters["platform"])
                if (request.url.encodedPath.endsWith("/search")) {
                    assertEquals(external.displayName, request.url.parameters["clubName"])
                } else if (!request.url.encodedPath.endsWith("/currentSeasonLeaderboard") &&
                    !request.url.encodedPath.endsWith("/allTimeLeaderboard")
                ) {
                    assertEquals(external.eaClubId, request.url.parameters["clubIds"] ?: request.url.parameters["clubId"])
                }
            }
        } finally {
            client.close()
            ActiveClub.setCurrent(original)
        }
    }

    @Test
    fun searchShowsAtMostFiveSortedResultsAcrossAllPlatformsAfterDeduplication() = runTest {
        val payload = (6 downTo 1).joinToString(prefix = "[", postfix = "]") {
            """{"clubId":"$it","name":"Club $it"}"""
        }
        val engine = MockEngine { respond(payload) }
        val client = HttpClient(engine)
        try {
            val results = EaClubStatsRepository(client).searchClubs("Club").getOrThrow()
            assertEquals(5, results.size)
            assertEquals(listOf("Club 1", "Club 1", "Club 1", "Club 2", "Club 2"), results.map { it.displayName })
            assertEquals(setOf("common-gen5", "common-gen4", "nx"), results.take(3).map { it.platform }.toSet())
            assertEquals(6, engine.requestHistory.size)
        } finally {
            client.close()
        }
    }

    @Test
    fun searchDeduplicatesWithinPlatformsButKeepsTheSameIdOnDifferentPlatforms() = runTest {
        val original = ActiveClub.current
        val catalog = ClubCatalog.all.toList()
        val engine = MockEngine { respond("""[{"clubId":"900","name":"External FC"}]""") }
        val client = HttpClient(engine)
        try {
            val result = EaClubStatsRepository(client).searchClubs(" External ").getOrThrow()
            assertEquals(setOf("common-gen5", "common-gen4", "nx"), result.map { it.platform }.toSet())
            assertEquals(3, result.size)
            assertEquals(6, engine.requestHistory.size)
            assertTrue(engine.requestHistory.all { it.url.parameters["clubName"] == "External" })
            assertTrue(engine.requestHistory.none { it.headers["Referer"].orEmpty().contains("clubId=") })
            assertEquals(original, ActiveClub.current)
            assertEquals(catalog, ClubCatalog.all)
        } finally {
            client.close()
        }
    }

    @Test
    fun searchRunsUpToThreeRequestsConcurrently() = runBlocking {
        var activeRequests = 0
        var maxConcurrentRequests = 0
        val requestCounterMutex = Mutex()
        val threeRequestsStarted = CompletableDeferred<Unit>()
        val client = HttpClient(
            MockEngine {
                requestCounterMutex.withLock {
                    activeRequests++
                    maxConcurrentRequests = maxOf(maxConcurrentRequests, activeRequests)
                    if (maxConcurrentRequests == 3) {
                        threeRequestsStarted.complete(Unit)
                    }
                }
                withTimeout(5_000.milliseconds) { threeRequestsStarted.await() }
                requestCounterMutex.withLock { activeRequests-- }
                respond("[]")
            },
        )
        try {
            assertTrue(EaClubStatsRepository(client).searchClubs("External").getOrThrow().isEmpty())
            assertEquals(3, requestCounterMutex.withLock { maxConcurrentRequests })
        } finally {
            client.close()
        }
    }

    @Test
    fun blockedSearchIsAnErrorRatherThanAnEmptySuccessfulResult() = runTest {
        val engine = MockEngine { respond("Blocked", HttpStatusCode.Forbidden) }
        val client = HttpClient(engine)
        try {
            val result = EaClubStatsRepository(client).searchClubs("External")
            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull()?.message.orEmpty().contains("EA"))
        } finally {
            client.close()
        }
    }

    @Test
    fun successfulEmptySearchIsNotAnError() = runTest {
        val client = HttpClient(MockEngine { respond("[]") })
        try {
            assertTrue(EaClubStatsRepository(client).searchClubs("Unknown").getOrThrow().isEmpty())
        } finally {
            client.close()
        }
    }

    @Test
    fun cancellingSearchStopsAllActiveAndQueuedRequests() = runBlocking {
        var requests = 0
        val requestCounterMutex = Mutex()
        val threeRequestsStarted = CompletableDeferred<Unit>()
        val client = HttpClient(
            MockEngine {
                requestCounterMutex.withLock {
                    requests++
                    if (requests == 3) threeRequestsStarted.complete(Unit)
                }
                awaitCancellation()
            },
        )
        val search = async { EaClubStatsRepository(client).searchClubs("External") }
        try {
            withTimeout(5_000.milliseconds) { threeRequestsStarted.await() }
            search.cancel()
            assertFailsWith<CancellationException> { search.await() }
            assertEquals(3, requestCounterMutex.withLock { requests })
        } finally {
            search.cancelAndJoin()
            client.close()
        }
    }

    @Test
    fun fullStatsCancellationIsPropagatedRatherThanReportedAsPartialData() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                if (request.url.encodedPath.endsWith("/overallStats")) {
                    respond("""{"900":{"wins":4}}""")
                } else {
                    throw CancellationException("Cancelled")
                }
            },
        )
        try {
            assertFailsWith<CancellationException> { EaClubStatsRepository(client).loadStats(external) }
        } finally {
            client.close()
        }
    }

    @Test
    fun blockedSecondaryEndpointsAreExplicitlyMarkedWhileKeepingAvailableStats() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                if (request.url.encodedPath.endsWith("/overallStats")) {
                    respond("""{"900":{"wins":4,"ties":1,"losses":2}}""")
                } else {
                    respond("Blocked", HttpStatusCode.Forbidden)
                }
            },
        )
        try {
            val result = EaClubStatsRepository(client).loadStats(external).getOrThrow()
            assertEquals(4, result.wins)
            assertTrue(result.playerStatsUnavailable)
            assertTrue(result.recentResultsError.orEmpty().contains("403"))
            assertTrue(result.recentResults.isEmpty())
            assertNull(result.currentDivision)
            assertTrue(result.currentDivisionError.orEmpty().contains("403"))
            assertNull(result.bestDivision)
            assertTrue(result.bestDivisionError.orEmpty().contains("403"))
            assertTrue(EaClubStatsRepository(client).loadRecentResults(external).isFailure)
        } finally {
            client.close()
        }
    }

    @Test
    fun divisionRequestCancellationIsPropagated() = runTest {
        val client = HttpClient(
            MockEngine { request ->
                when {
                    request.url.encodedPath.endsWith("/overallStats") -> respond("""{"900":{"wins":4}}""")
                    request.url.encodedPath.endsWith("/search") -> throw CancellationException("Cancelled")
                    else -> respond("[]")
                }
            },
        )
        try {
            assertFailsWith<CancellationException> { EaClubStatsRepository(client).loadStats(external) }
        } finally {
            client.close()
        }
    }

    @Test
    fun unavailableOrMalformedDivisionDataDoesNotDiscardOtherStatistics() = runTest {
        listOf(
            "[]",
            """[{"clubId":"999","currentDivision":"1"}]""",
            """[{"clubId":"900","currentDivision":"7"}]""",
            "invalid json",
        ).forEach { payload ->
            val client = HttpClient(
                MockEngine { request ->
                    when {
                        request.url.encodedPath.endsWith("/overallStats") -> respond("""{"900":{"wins":4}}""")
                        request.url.encodedPath.endsWith("/search") -> respond(payload)
                        else -> respond("[]")
                    }
                },
            )
            try {
                val stats = EaClubStatsRepository(client).loadStats(external).getOrThrow()
                assertEquals(4, stats.wins)
                assertNull(stats.currentDivision)
                assertNotNull(stats.currentDivisionError)
                assertNull(stats.bestDivision)
                assertNotNull(stats.bestDivisionError)
            } finally {
                client.close()
            }
        }
    }
}
