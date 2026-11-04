package com.example.ofcapp.data.repository.clubstats

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Instant

class ArchivedPlayerMatchStatsTest {
    @Test
    fun mapsArchiveMillisecondsZerosAndMissingMetrics() {
        val archived = ArchivedPlayerMatchStats(1760000000000, goals = 0, assists = 2, eaRating = 8.4)
        val match = archived.toDomain()
        assertEquals(Instant.fromEpochSeconds(1760000000), match.playedAt)
        assertEquals(0, match.goals)
        assertEquals(2, match.assists)
        assertEquals(null, match.passSuccessRate)
        assertEquals(8.4, match.eaRating)
    }

    @Test
    fun decodesBackendDocumentAndRejectsInvalidMetrics() {
        val json = Json { ignoreUnknownKeys = true }
        val archived = json.decodeFromString<ArchivedPlayerMatchStats>(
            """{"matchId":"m1","playerId":"p1","playedAt":1760000000000,"goals":0,"assists":2,"passSuccessRate":80}""",
        )
        assertEquals(80, archived.toDomain().passSuccessRate)
        assertFailsWith<IllegalArgumentException> { archived.copy(passSuccessRate = 101).toDomain() }
        assertFailsWith<IllegalArgumentException> { archived.copy(eaRating = 10.1).toDomain() }
        assertFailsWith<IllegalArgumentException> { archived.copy(goals = -1).toDomain() }
        assertFailsWith<IllegalArgumentException> { archived.copy(playedAt = 0).toDomain() }
    }
}
