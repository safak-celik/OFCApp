package com.example.clubsrating.feature.clubstats.data.repository

import com.example.clubsrating.config.ClubDefinition
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReviewClubRoutingTest {
    private val review = ClubDefinition("review", "999000001", "common-gen5", "CTR Test FC")
    private val real = ClubDefinition("real", "900", "common-gen5", "Real FC")
    private val sampleHost = "us-central1-ofcapp.cloudfunctions.net"
    private val eaHost = "proclubs.ea.com"

    @Test
    fun everyRequestForTheReviewTeamGoesToTheSampleData() = runTest {
        val engine = MockEngine { respond("[]") }
        val client = HttpClient(engine)
        try {
            EaClubStatsRepository(client).loadClubSummary(review)
            assertTrue(engine.requestHistory.isNotEmpty())
            assertEquals(setOf(sampleHost), engine.requestHistory.map { it.url.host }.toSet())
            assertTrue(engine.requestHistory.all { it.url.encodedPath.startsWith("/fakeEa/api/fc/") })
        } finally {
            client.close()
        }
    }

    @Test
    fun everyRequestForAnotherClubGoesToEa() = runTest {
        val engine = MockEngine { respond("[]") }
        val client = HttpClient(engine)
        try {
            EaClubStatsRepository(client).loadClubSummary(real)
            assertTrue(engine.requestHistory.isNotEmpty())
            assertEquals(setOf(eaHost), engine.requestHistory.map { it.url.host }.toSet())
        } finally {
            client.close()
        }
    }

    @Test
    fun aRankCachedForTheReviewTeamIsNotServedToAnotherClub() = runTest {
        val engine = MockEngine { request ->
            val rank = if (request.url.host == sampleHost) 42 else 7
            respond(
                if (request.url.encodedPath.endsWith("/currentSeasonLeaderboard")) {
                    """[{"clubId":"999000001","rank":$rank},{"clubId":"900","rank":$rank}]"""
                } else {
                    "[]"
                },
            )
        }
        val client = HttpClient(engine)
        try {
            val repository = EaClubStatsRepository(client)
            assertEquals(42, repository.loadClubSummary(review).getOrThrow().leaderboardRank)
            assertEquals(7, repository.loadClubSummary(real).getOrThrow().leaderboardRank)
        } finally {
            client.close()
        }
    }
}
