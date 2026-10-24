package com.example.ofcapp.data.repository.clubstats

import com.example.ofcapp.config.ClubDefinition
import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RecentClubsRepositoryTest {
    private val club = ClubDefinition("first", "900", "common-gen5", "First FC")

    @Test
    fun favoritesSurviveClearingHistoryAndReloadingTheRepository() {
        val settings = MapSettings()
        val repository = RecentClubsRepository(settings)
        assertEquals(listOf(club), repository.record(club).getOrThrow())
        assertEquals(listOf(club), repository.toggleFavorite(club).getOrThrow())
        repository.clear().getOrThrow()

        val reloaded = RecentClubsRepository(settings)
        assertTrue(reloaded.load().getOrThrow().isEmpty())
        assertEquals(listOf(club), reloaded.loadFavorites().getOrThrow())
        assertTrue(reloaded.toggleFavorite(club.copy(platform = "COMMON-GEN5")).getOrThrow().isEmpty())
        assertTrue(reloaded.loadFavorites().getOrThrow().isEmpty())
    }

    @Test
    fun favoritesAreDistinctByPlatformAndIdAndLimitedToTenWithoutLosingSavedEntries() {
        val repository = RecentClubsRepository(MapSettings())
        val clubs = (1..10).map { id -> club.copy(key = "$id", eaClubId = "$id", displayName = "Club $id") }
        clubs.forEach { assertTrue(repository.toggleFavorite(it).isSuccess) }
        assertEquals(clubs.reversed(), repository.loadFavorites().getOrThrow())

        assertTrue(repository.toggleFavorite(clubs.first().copy(displayName = "Renamed")).getOrThrow().size == 9)
        assertEquals(10, repository.toggleFavorite(clubs.first()).getOrThrow().size)
        assertFalse(repository.toggleFavorite(club.copy(eaClubId = "11")).isSuccess)
        val reordered = listOf(clubs.first()) + clubs.drop(1).reversed()
        assertEquals(reordered, repository.loadFavorites().getOrThrow())
        (1..12).forEach { id -> repository.record(club.copy(eaClubId = "$id")).getOrThrow() }
        assertEquals(10, repository.load().getOrThrow().size)
        assertEquals(reordered, repository.loadFavorites().getOrThrow())
    }

    @Test
    fun corruptedHistoryDoesNotPreventFavoritesFromLoading() {
        val settings = MapSettings()
        val repository = RecentClubsRepository(settings)
        repository.toggleFavorite(club).getOrThrow()
        settings.putString("recent_browsed_clubs_v1", "not-json")

        assertTrue(repository.load().isFailure)
        assertEquals(listOf(club), repository.loadFavorites().getOrThrow())
        repository.clear().getOrThrow()
        assertEquals(listOf(club), repository.loadFavorites().getOrThrow())
    }
}
