package com.example.clubsrating.feature.clubstats.data.repository

import com.example.clubsrating.config.ClubDefinition
import com.russhwolf.settings.MapSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsRecentClubsRepositoryTest {
    private val club = ClubDefinition("first", "900", "common-gen5", "First FC")

    @Test
    fun onlyTwoBellsCanBeEnabledWhileFiveFavoritesRemainAvailable() {
        val settings = MapSettings()
        val repository = SettingsRecentClubsRepository(settings)
        val clubs = (1..5).map { club.copy(eaClubId = "$it") }
        clubs.forEach { repository.toggleFavorite(it).getOrThrow() }
        repository.setMatchNotifications(clubs[0], true).getOrThrow()
        repository.setMatchNotifications(clubs[1], true).getOrThrow()
        assertTrue(repository.setMatchNotifications(clubs[2], true).isFailure)
        assertEquals(2, repository.loadMatchSubscriptions().getOrThrow().size)
        assertEquals(5, repository.loadFavorites().getOrThrow().size)
        assertEquals(2, repository.setMatchNotifications(clubs[0], true).getOrThrow().size)
        repository.setMatchNotifications(clubs[0], false).getOrThrow()
        repository.setMatchNotifications(clubs[2], true).getOrThrow()
        assertEquals(listOf("2", "3"), SettingsRecentClubsRepository(settings).loadMatchSubscriptions().getOrThrow().map { it.clubId })
    }

    @Test
    fun favoritesSurviveClearingHistoryAndReloadingTheRepository() {
        val settings = MapSettings()
        val repository = SettingsRecentClubsRepository(settings)
        assertEquals(listOf(club), repository.record(club).getOrThrow())
        assertEquals(listOf(club), repository.toggleFavorite(club).getOrThrow())
        repository.clear().getOrThrow()

        val reloaded = SettingsRecentClubsRepository(settings)
        assertTrue(reloaded.load().getOrThrow().isEmpty())
        assertEquals(listOf(club), reloaded.loadFavorites().getOrThrow())
        assertTrue(reloaded.toggleFavorite(club.copy(platform = "COMMON-GEN5")).getOrThrow().isEmpty())
        assertTrue(reloaded.loadFavorites().getOrThrow().isEmpty())
    }

    @Test
    fun favoritesAreDistinctByPlatformAndIdAndLimitedToFiveWithoutLosingSavedEntries() {
        val repository = SettingsRecentClubsRepository(MapSettings())
        val clubs = (1..5).map { id -> club.copy(key = "$id", eaClubId = "$id", displayName = "Club $id") }
        clubs.forEach { assertTrue(repository.toggleFavorite(it).isSuccess) }
        assertEquals(clubs.reversed(), repository.loadFavorites().getOrThrow())

        assertEquals(4, repository.toggleFavorite(clubs.first().copy(displayName = "Renamed")).getOrThrow().size)
        assertEquals(5, repository.toggleFavorite(clubs.first()).getOrThrow().size)
        assertFalse(repository.toggleFavorite(club.copy(eaClubId = "6")).isSuccess)
        val reordered = listOf(clubs.first()) + clubs.drop(1).reversed()
        assertEquals(reordered, repository.loadFavorites().getOrThrow())
        (1..12).forEach { id -> repository.record(club.copy(eaClubId = "$id")).getOrThrow() }
        assertEquals(5, repository.load().getOrThrow().size)
        assertEquals(reordered, repository.loadFavorites().getOrThrow())
    }

    @Test
    fun historyEvictsOldestIndependentlyOfFavoriteCapacity() {
        val settings = MapSettings()
        val repository = SettingsRecentClubsRepository(settings)
        val clubs = (1..9).map { club.copy(eaClubId = "$it") }
        clubs.take(6).forEach { repository.record(it).getOrThrow() }
        assertEquals(listOf("6", "5", "4", "3", "2"), repository.load().getOrThrow().map { it.eaClubId })
        repository.record(clubs[2]).getOrThrow()
        assertEquals(listOf("3", "6", "5", "4", "2"), repository.load().getOrThrow().map { it.eaClubId })
        repository.toggleFavorite(clubs[6]).getOrThrow()
        assertEquals(listOf("3", "6", "5", "4", "2"), repository.load().getOrThrow().map { it.eaClubId })
        repository.toggleFavorite(clubs[7]).getOrThrow()
        assertEquals(listOf("3", "6", "5", "4", "2"), repository.load().getOrThrow().map { it.eaClubId })
        repository.toggleFavorite(clubs[8]).getOrThrow()
        assertEquals(listOf("3", "6", "5", "4", "2"), repository.load().getOrThrow().map { it.eaClubId })
        repository.record(clubs[6]).getOrThrow()
        assertEquals(listOf("3", "6", "5", "4", "2"), repository.load().getOrThrow().map { it.eaClubId })
        repository.record(clubs[0]).getOrThrow()
        assertEquals(listOf("1", "3", "6", "5", "4"), repository.load().getOrThrow().map { it.eaClubId })
        repository.toggleFavorite(clubs[6]).getOrThrow()
        val reloaded = SettingsRecentClubsRepository(settings)
        assertEquals(listOf("1", "3", "6", "5", "4"), reloaded.load().getOrThrow().map { it.eaClubId })
        reloaded.record(clubs[3]).getOrThrow()
        assertEquals(listOf("4", "1", "3", "6", "5"), reloaded.load().getOrThrow().map { it.eaClubId })
    }

    @Test
    fun selectingAnExistingHistoryItemAsFavoriteRemovesItBeforeTruncation() {
        val repository = SettingsRecentClubsRepository(MapSettings())
        val clubs = (1..5).map { club.copy(eaClubId = "$it") }
        clubs.forEach { repository.record(it).getOrThrow() }
        repository.toggleFavorite(clubs[2].copy(platform = "COMMON-GEN5")).getOrThrow()
        assertEquals(listOf("5", "4", "2", "1"), repository.load().getOrThrow().map { it.eaClubId })
    }

    @Test
    fun legacyFavoritesPreserveBellSubscriptionsAndNewestOtherFavorite() {
        val settings = MapSettings()
        settings.putString(
            "favorite_browsed_clubs_v1",
            (7 downTo 1).joinToString(prefix = "[", postfix = "]") {
                """{"key":"$it","clubId":"$it","platform":"common-gen5","name":"Club $it"}"""
            },
        )
        settings.putString(
            "favorite_match_subscriptions_v1",
            """[{"clubId":"1","platform":"common-gen5","displayName":"Club 1","activationId":"one"},""" +
                """{"clubId":"2","platform":"common-gen5","displayName":"Club 2","activationId":"two"}]""",
        )
        settings.putString(
            "recent_browsed_clubs_v1",
            (10 downTo 1).joinToString(prefix = "[", postfix = "]") {
                """{"key":"$it","clubId":"$it","platform":"common-gen5","name":"Club $it"}"""
            },
        )
        val repository = SettingsRecentClubsRepository(settings)
        assertEquals(listOf("7", "6", "5", "2", "1"), repository.loadFavorites().getOrThrow().map { it.eaClubId })
        assertEquals(listOf("one", "two"), repository.loadMatchSubscriptions().getOrThrow().map { it.activationId })
        assertEquals(listOf("10", "9", "8", "4", "3"), repository.load().getOrThrow().map { it.eaClubId })
        val reloaded = SettingsRecentClubsRepository(settings)
        assertEquals(listOf("7", "6", "5", "2", "1"), reloaded.loadFavorites().getOrThrow().map { it.eaClubId })
        assertEquals(listOf("one", "two"), reloaded.loadMatchSubscriptions().getOrThrow().map { it.activationId })
        assertEquals(listOf("10", "9", "8", "4", "3"), reloaded.load().getOrThrow().map { it.eaClubId })
    }

    @Test
    fun corruptedHistoryDoesNotPreventFavoritesFromLoading() {
        val settings = MapSettings()
        val repository = SettingsRecentClubsRepository(settings)
        repository.toggleFavorite(club).getOrThrow()
        settings.putString("recent_browsed_clubs_v1", "not-json")

        assertTrue(repository.load().isFailure)
        assertEquals(listOf(club), repository.loadFavorites().getOrThrow())
        repository.clear().getOrThrow()
        assertEquals(listOf(club), repository.loadFavorites().getOrThrow())
    }

    @Test
    fun existingAndNewFavoritesRequireExplicitNotificationOptIn() {
        val repository = SettingsRecentClubsRepository(MapSettings())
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
        val repository = SettingsRecentClubsRepository(settings)
        repository.toggleFavorite(club).getOrThrow()
        val initial = repository.setMatchNotifications(club, true).getOrThrow().single()
        repository.clear().getOrThrow()
        val reloaded = SettingsRecentClubsRepository(settings)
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
        val repository = SettingsRecentClubsRepository(MapSettings())
        repository.toggleFavorite(club).getOrThrow()
        val initial = repository.setMatchNotifications(club, true).getOrThrow().single()
        assertTrue(repository.setMatchNotifications(club, false).getOrThrow().isEmpty())
        val reenabled = repository.setMatchNotifications(club, true).getOrThrow().single()
        assertFalse(initial.activationId == reenabled.activationId)
        assertEquals(listOf(club), repository.loadFavorites().getOrThrow())
    }
}
