package com.example.ofcapp.auth

import com.example.ofcapp.config.ClubDefinition
import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PlayerRosterCacheTest {
    @Test
    fun savedRosterSurvivesCacheRecreationAndDoesNotLeakToOtherClubs() {
        val settings = MapSettings()
        val club = ClubDefinition("roster_test", "100", "common-gen5", "Our Club")
        PlayerRosterCache(settings).save(club, listOf("Alex", " Sam ", "Alex")).getOrThrow()

        val restored = PlayerRosterCache(settings)
        assertEquals(listOf("Alex", "Sam"), restored.load(club).getOrThrow())
        assertTrue(restored.load(club.copy(key = "another_club")).getOrThrow().isEmpty())
        assertTrue(restored.load(club.copy(eaClubId = "200")).isFailure)
        assertTrue(restored.save(club, emptyList()).isFailure)
        assertEquals(listOf("Alex", "Sam"), restored.load(club).getOrThrow())
    }
}
