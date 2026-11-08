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
    fun onlyTwoBellsCanBeEnabledWhileTenFavoritesRemainAvailable() {
        val settings = MapSettings()
        val repository = RecentClubsRepository(settings)
        val clubs = (1..10).map { club.copy(eaClubId = "$it") }
        clubs.forEach { repository.toggleFavorite(it).getOrThrow() }
        repository.setMatchNotifications(clubs[0], true).getOrThrow()
        repository.setMatchNotifications(clubs[1], true).getOrThrow()
        assertTrue(repository.setMatchNotifications(clubs[2], true).isFailure)
        assertEquals(2, repository.loadMatchSubscriptions().getOrThrow().size)
        assertEquals(10, repository.loadFavorites().getOrThrow().size)
        assertEquals(2, repository.setMatchNotifications(clubs[0], true).getOrThrow().size)
        repository.setMatchNotifications(clubs[0], false).getOrThrow()
        repository.setMatchNotifications(clubs[2], true).getOrThrow()
        assertEquals(listOf("2", "3"), RecentClubsRepository(settings).loadMatchSubscriptions().getOrThrow().map { it.clubId })
    }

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

        assertEquals(repository.toggleFavorite(clubs.first().copy(displayName = "Renamed")).getOrThrow().size, 9)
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

    @Test
    fun existingAndNewFavoritesRequireExplicitNotificationOptIn() {
        val repository = RecentClubsRepository(MapSettings())
        repository.toggleFavorite(club).getOrThrow()
        assertTrue(repository.loadMatchSubscriptions().getOrThrow().isEmpty())
        assertTrue(repository.setMatchNotifications(club.copy(eaClubId = "901"), true).isFailure)
        val subscription = repository.setMatchNotifications(club, true).getOrThrow().single()
        assertEquals("ea_common-gen5_900", subscription.key)
        assertEquals(subscription, repository.setMatchNotifications(club, true).getOrThrow().single())
    }

    @Test
    fun subscriptionsSurviveRestartAndHistoryClearingButNotFavoriteRemoval() {
        val settings = MapSettings()
        val repository = RecentClubsRepository(settings)
        repository.toggleFavorite(club).getOrThrow()
        val initial = repository.setMatchNotifications(club, true).getOrThrow().single()
        repository.clear().getOrThrow()
        val reloaded = RecentClubsRepository(settings)
        assertEquals(initial, reloaded.loadMatchSubscriptions().getOrThrow().single())
        reloaded.toggleFavorite(club.copy(platform = "COMMON-GEN5")).getOrThrow()
        assertTrue(reloaded.loadMatchSubscriptions().getOrThrow().isEmpty())
        reloaded.toggleFavorite(club).getOrThrow()
        assertTrue(reloaded.loadMatchSubscriptions().getOrThrow().isEmpty())
        val reenabled = reloaded.setMatchNotifications(club, true).getOrThrow().single()
        assertFalse(initial.activationId == reenabled.activationId)
    }

    @Test
    fun mutingAndReenablingCreatesANewActivationWithoutChangingFavorites() {
        val repository = RecentClubsRepository(MapSettings())
        repository.toggleFavorite(club).getOrThrow()
        val initial = repository.setMatchNotifications(club, true).getOrThrow().single()
        assertTrue(repository.setMatchNotifications(club, false).getOrThrow().isEmpty())
        val reenabled = repository.setMatchNotifications(club, true).getOrThrow().single()
        assertFalse(initial.activationId == reenabled.activationId)
        assertEquals(listOf(club), repository.loadFavorites().getOrThrow())
    }
}
