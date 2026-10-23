package com.example.ofcapp.data.repository.clubstats

import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubCatalog
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EaClubStatsRepositoryTest {
    private val external = ClubDefinition("external", "900", "common-gen4", "External FC")

    @Test
    fun everyDetailsRequestUsesTheExplicitClubAndPlatformWithoutMutatingGlobalContext() = runTest {
        val original = ActiveClub.current
        val catalog = ClubCatalog.all.toList()
        val engine = MockEngine { request ->
            respond(
                when {
                    request.url.encodedPath.endsWith("/overallStats") -> """{"900":{"wins":4,"ties":1,"losses":2}}"""
                    request.url.encodedPath.endsWith("/members/stats") -> """[{"name":"Scorer","goals":7,"assists":3,"gamesPlayed":7}]"""
                    request.url.encodedPath.endsWith("/matches") ->
                        """[{"matchId":"external-match","clubs":{"900":{"goals":3},"100":{"goals":1,"details":{"name":"Opponent"}}}}]"""
                    else -> error("Unexpected endpoint: ${request.url}")
                },
            )
        }
        val client = HttpClient(engine)
        try {
            val result = EaClubStatsRepository(client).loadStats(external, ProClubMatchType.FRIENDLIES).getOrThrow()
            assertEquals("External FC", result.clubName)
            assertEquals(4, result.wins)
            assertEquals("Scorer", result.playerStats.single().playerName)
            assertEquals("3:1", result.recentResults.single().score)
            assertEquals("Opponent", result.recentResults.single().opponentName)
            assertFalse(result.playerStatsUnavailable)
            assertNull(result.recentResultsError)
            assertEquals(3, engine.requestHistory.size)
            engine.requestHistory.forEach { request ->
                assertEquals(external.platform, request.url.parameters["platform"])
                assertEquals(external.eaClubId, request.url.parameters["clubIds"] ?: request.url.parameters["clubId"])
                assertTrue(assertNotNull(request.headers["Referer"]).contains("clubId=900&platform=common-gen4"))
            }
            assertEquals("friendlyMatch", engine.requestHistory.last().url.parameters["matchType"])
            assertEquals(original, ActiveClub.current)
            assertEquals(catalog, ClubCatalog.all)
        } finally {
            client.close()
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
            assertEquals(3, engine.requestHistory.size)
            engine.requestHistory.forEach { request ->
                assertEquals(external.platform, request.url.parameters["platform"])
                assertEquals(external.eaClubId, request.url.parameters["clubIds"] ?: request.url.parameters["clubId"])
            }
        } finally {
            client.close()
            ActiveClub.setCurrent(original)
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
    fun cancellationStopsSearchInsteadOfContinuingAcrossOtherPlatforms() = runTest {
        var requests = 0
        val client = HttpClient(
            MockEngine {
                requests++
                throw CancellationException("Cancelled")
            },
        )
        try {
            assertFailsWith<CancellationException> { EaClubStatsRepository(client).searchClubs("External") }
            assertEquals(1, requests)
        } finally {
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
            assertTrue(EaClubStatsRepository(client).loadRecentResults(external).isFailure)
        } finally {
            client.close()
        }
    }
}
