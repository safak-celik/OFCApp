package com.example.clubsrating.feature.clubstats.data.repository

import com.example.clubsrating.config.ActiveClub
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.feature.clubstats.domain.model.ClubDivision
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class EaClubStatsCacheTest {
    private val club = ClubDefinition("external", "900", "common-gen4", "External FC")

    @Test
    fun repeatedRefreshesReuseDataAndRespectFiveAndThirtyMinuteBoundaries() = runTest {
        var elapsed = Duration.ZERO
        val engine = MockEngine { respond(payload(it.url.encodedPath)) }
        val client = HttpClient(engine)
        try {
            val repository = EaClubStatsRepository(client, elapsedTime = { elapsed })
            repository.loadStats(club).getOrThrow()
            assertEquals(8, engine.requestHistory.size)
            elapsed = 5.minutes - 1.milliseconds
            repeat(10) { repository.loadStats(club).getOrThrow() }
            assertEquals(8, engine.requestHistory.size)
            elapsed = 5.minutes
            repository.loadStats(club).getOrThrow()
            assertEquals(15, engine.requestHistory.size)
            assertEquals(2, engine.requestHistory.count { it.url.encodedPath.endsWith("/allTimeLeaderboard/search") })
            assertEquals(1, engine.requestHistory.count { it.url.encodedPath.endsWith("/allTimeLeaderboard") })
            elapsed = 30.minutes - 1.milliseconds
            repository.loadStats(club).getOrThrow()
            assertEquals(22, engine.requestHistory.size)
            elapsed = 30.minutes
            repository.loadStats(club).getOrThrow()
            assertEquals(23, engine.requestHistory.size)
            assertEquals(3, engine.requestHistory.count { it.url.encodedPath.endsWith("/allTimeLeaderboard/search") })
            assertEquals(2, engine.requestHistory.count { it.url.encodedPath.endsWith("/allTimeLeaderboard") })
        } finally {
            client.close()
        }
    }

    @Test
    fun summaryDetailsAndPlayerViewsShareResponsesAndKeepRequestedMatchLimits() = runTest {
        val original = ActiveClub.current
        ActiveClub.setCurrent(club)
        val engine = MockEngine { respond(payload(it.url.encodedPath)) }
        val client = HttpClient(engine)
        try {
            val repository = EaClubStatsRepository(client)
            val summary = repository.loadClubSummary(club).getOrThrow()
            assertEquals(ClubDivision.DIVISION_2, summary.currentDivision)
            assertEquals(ClubDivision.DIVISION_1, summary.bestDivision)
            assertEquals(8, engine.requestHistory.size)
            assertEquals(ClubDivision.DIVISION_2, repository.loadStats(club).getOrThrow().currentDivision)
            assertEquals(10, engine.requestHistory.size)
            assertEquals(1, engine.requestHistory.count { it.url.encodedPath.endsWith("/playoffAchievements") })
            assertEquals(listOf("Alex"), repository.loadPlayerNames(club).getOrThrow())
            assertEquals("Alex", repository.loadPlayerStats("Alex").getOrThrow().playerName)
            assertEquals(10, engine.requestHistory.size)
            assertEquals(5, repository.loadRecentResults(club).getOrThrow().size)
            assertEquals(10, repository.loadRecentResults(club, maxResults = 10).getOrThrow().size)
            assertEquals(10, engine.requestHistory.size)
            assertEquals("Renamed", repository.loadStats(club.copy(displayName = "Renamed")).getOrThrow().clubName)
        } finally {
            client.close()
            ActiveClub.setCurrent(original)
        }
    }

    @Test
    fun ranksAreSharedPerPlatformWhileClubsPlatformsAndMatchTypesRemainSeparate() = runTest {
        val engine = MockEngine { respond(payload(it.url.encodedPath)) }
        val client = HttpClient(engine)
        try {
            val repository = EaClubStatsRepository(client)
            assertEquals(42, repository.loadClubSummary(club).getOrThrow().leaderboardRank)
            val second = club.copy(eaClubId = "901", displayName = "Second FC")
            assertEquals(43, repository.loadClubSummary(second).getOrThrow().leaderboardRank)
            assertEquals(14, engine.requestHistory.size)
            assertEquals(1, engine.requestHistory.count { it.url.encodedPath.endsWith("/currentSeasonLeaderboard") })
            repository.loadClubSummary(second.copy(platform = "nx")).getOrThrow()
            assertEquals(22, engine.requestHistory.size)
            assertEquals(
                6,
                engine.requestHistory.count {
                    it.url.encodedPath.endsWith("/matches") && it.url.parameters["platform"] == "common-gen4"
                },
            )
        } finally {
            client.close()
        }
    }

    @Test
    fun configuredDurationsCanBeChangedIndependentlyAndZeroDisablesCaching() = runTest {
        var elapsed = Duration.ZERO
        val engine = MockEngine { respond(payload(it.url.encodedPath)) }
        val client = HttpClient(engine)
        try {
            val repository = EaClubStatsRepository(
                client,
                cacheConfig = EaCacheConfig(matches = 2.seconds, bestDivision = 3.seconds, memberStats = Duration.ZERO),
                elapsedTime = { elapsed },
            )
            repository.loadStats(club).getOrThrow()
            repository.loadStats(club).getOrThrow()
            assertEquals(9, engine.requestHistory.size)
            elapsed = 2.seconds
            repository.loadStats(club).getOrThrow()
            assertEquals(11, engine.requestHistory.size)
            elapsed = 3.seconds
            repository.loadStats(club).getOrThrow()
            assertEquals(14, engine.requestHistory.size)
        } finally {
            client.close()
        }
    }

    @Test
    fun forbiddenMalformedAndMissingDivisionResponsesAreRetriedRatherThanCached() = runTest {
        var reply = "Blocked"
        var status = HttpStatusCode.Forbidden
        val engine = MockEngine { request ->
            if (request.url.encodedPath.endsWith("/matches")) respond(reply, status) else respond(payload(request.url.encodedPath))
        }
        val client = HttpClient(engine)
        try {
            val repository = EaClubStatsRepository(client)
            assertTrue(repository.loadRecentResults(club).isFailure)
            status = HttpStatusCode.OK
            for (invalid in listOf("invalid json", "null", "\"not results\"")) {
                reply = invalid
                assertTrue(repository.loadRecentResults(club).isFailure)
            }
            reply = "[]"
            assertTrue(repository.loadRecentResults(club).getOrThrow().isEmpty())
            repository.loadRecentResults(club).getOrThrow()
            assertEquals(5, engine.requestHistory.size)
        } finally {
            client.close()
        }
        var division = "[]"
        val divisionsEngine = MockEngine { request ->
            respond(if (request.url.encodedPath.endsWith("/currentSeasonLeaderboard/search")) division else payload(request.url.encodedPath))
        }
        val divisionsClient = HttpClient(divisionsEngine)
        try {
            val repository = EaClubStatsRepository(divisionsClient)
            assertNotNull(repository.loadStats(club).getOrThrow().currentDivisionError)
            division = """[{"clubId":"900","currentDivision":"2"}]"""
            assertEquals(ClubDivision.DIVISION_1, repository.loadStats(club).getOrThrow().currentDivision)
            assertEquals(9, divisionsEngine.requestHistory.size)
        } finally {
            divisionsClient.close()
        }
    }

    @Test
    fun simultaneousRepositoryCallsIssueOnlyOneMatchRequest() = runTest {
        val response = CompletableDeferred<Unit>()
        val started = CompletableDeferred<Unit>()
        var requests = 0
        val client = HttpClient(
            MockEngine {
                requests++
                started.complete(Unit)
                response.await()
                respond(payload("/matches"))
            },
        )
        try {
            val repository = EaClubStatsRepository(client)
            val first = async { repository.loadRecentResults(club) }
            started.await()
            val second = async { repository.loadRecentResults(club, maxResults = 10) }
            runCurrent()
            response.complete(Unit)
            assertEquals(5, first.await().getOrThrow().size)
            assertEquals(10, second.await().getOrThrow().size)
            assertEquals(1, requests)
        } finally {
            client.close()
        }
    }

    @Test
    fun statsAndSearchSummariesExposeRetainedDataOnlyAfterRefreshFails() = runTest {
        var elapsed = Duration.ZERO
        var now = Instant.parse("2026-01-01T10:00:00Z")
        var offline = false
        val engine = MockEngine { request ->
            if (offline) respond("Blocked", HttpStatusCode.Forbidden) else respond(payload(request.url.encodedPath))
        }
        val client = HttpClient(engine)
        try {
            val repository = EaClubStatsRepository(client, elapsedTime = { elapsed }, now = { now })
            assertNull(repository.loadStats(club).getOrThrow().staleStatsSince)
            assertNull(repository.loadClubSummary(club).getOrThrow().staleSince)
            elapsed = 5.minutes
            now = Instant.parse("2026-01-01T10:05:00Z")
            offline = true
            val stats = repository.loadStats(club).getOrThrow()
            val fetchedAt = Instant.parse("2026-01-01T10:00:00Z")
            assertEquals(fetchedAt, stats.staleStatsSince)
            assertEquals(fetchedAt, stats.staleResultsSince)
            assertEquals(5, stats.recentResults.size)
            assertEquals(ClubDivision.DIVISION_2, stats.currentDivision)
            assertEquals(ClubDivision.DIVISION_1, stats.playoffSeasons?.single()?.division)
            assertEquals(fetchedAt, repository.loadClubSummary(club).getOrThrow().staleSince)
            assertEquals(fetchedAt, repository.loadRecentResultsWithFallback(club).getOrThrow().staleSince)
            val personal = EaPlayerMatchHistoryRepository(ClubStatsRepositoryAdapter(repository)).loadRecentMatches(club, "Alex")
            assertEquals(fetchedAt, personal.staleSince)
            assertTrue(personal.errors.isEmpty())
            assertTrue(repository.loadRecentResults(club).isFailure)
            assertTrue(repository.loadPlayerNames(club).isFailure)
            assertTrue(repository.loadRecentResultsWithFallback(club.copy(eaClubId = "999")).isFailure)
            offline = false
            val refreshed = repository.loadStats(club).getOrThrow()
            assertNull(refreshed.staleStatsSince)
            assertNull(refreshed.staleResultsSince)
        } finally {
            client.close()
        }
    }

    @Test
    fun playoffHistoryUsesStaleDataWhenOnlyItsRefreshFails() = runTest {
        var elapsed = Duration.ZERO
        val fetchedAt = Instant.parse("2026-01-01T10:00:00Z")
        val engine = MockEngine { request ->
            if (elapsed >= 5.minutes && request.url.encodedPath.endsWith("/playoffAchievements")) {
                respond("Blocked", HttpStatusCode.Forbidden)
            } else {
                respond(payload(request.url.encodedPath))
            }
        }
        val client = HttpClient(engine)
        try {
            val repository = EaClubStatsRepository(client, elapsedTime = { elapsed }, now = { fetchedAt })
            assertNull(repository.loadStats(club).getOrThrow().staleStatsSince)
            elapsed = 5.minutes
            val stats = repository.loadStats(club).getOrThrow()
            assertEquals(ClubDivision.DIVISION_1, stats.playoffSeasons?.single()?.division)
            assertNull(stats.playoffSeasonsError)
            assertEquals(fetchedAt, stats.staleStatsSince)
            val summary = repository.loadClubSummary(club).getOrThrow()
            assertEquals(ClubDivision.DIVISION_1, summary.bestDivision)
            assertEquals(fetchedAt, summary.staleSince)
        } finally {
            client.close()
        }
    }

    private fun payload(path: String): String = when {
        path.endsWith("/overallStats") -> """{"900":{"wins":2},"901":{"wins":3}}"""
        path.endsWith("/members/stats") -> """[{"name":"Alex","goals":7,"gamesPlayed":4}]"""
        path.endsWith("/currentSeasonLeaderboard/search") ->
            """[{"clubId":"900","currentDivision":"3"},{"clubId":"901","currentDivision":"4"}]"""
        path.endsWith("/allTimeLeaderboard/search") ->
            """[{"clubId":"900","bestDivision":"1"},{"clubId":"901","bestDivision":"2"}]"""
        path.endsWith("/currentSeasonLeaderboard") -> """[{"clubId":"900","rank":"42"},{"clubId":"901","rank":"43"}]"""
        path.endsWith("/allTimeLeaderboard") -> """[{"clubId":"900","rank":"79"},{"clubId":"901","rank":"80"}]"""
        path.endsWith("/playoffAchievements") -> """[{"seasonId":"2","seasonName":"CLUBS_LEAGUE_SEASON_01","bestDivision":"2"}]"""
        path.endsWith("/matches") -> (1..12).joinToString(prefix = "[", postfix = "]") {
            """{"matchId":"$it","timestamp":${1760000000 + it},"clubs":{"900":{"goals":1},"901":{"goals":0}}}"""
        }
        else -> error("Unexpected endpoint: $path")
    }
}
