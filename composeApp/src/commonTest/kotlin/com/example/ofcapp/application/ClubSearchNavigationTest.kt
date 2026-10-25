package com.example.ofcapp.application

import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import kotlinx.serialization.PolymorphicSerializer
import kotlin.test.Test
import kotlin.test.assertEquals

class ClubSearchNavigationTest {
    @Test
    fun searchAndDetailsRoutesRoundTripUsingTheAppNavigationSerializer() {
        val serializer = PolymorphicSerializer(NavKey::class)
        val routes = listOf(ClubSearchRoute, ClubDetailsRoute("900", "common-gen4", "External FC"))
        routes.forEach { route ->
            val saved = encodeToSavedState(serializer, route, appNav3Config)
            assertEquals(route, decodeFromSavedState(serializer, saved, appNav3Config))
        }
    }

    @Test
    fun searchingAgainFromDetailsReturnsToTheExistingSearch() {
        val firstClub = ClubDetailsRoute("900", "common-gen4", "External FC")
        val nextClub = ClubDetailsRoute("100", "common-gen5", "Next FC")
        val backStack = mutableListOf<NavKey>(ClubStatsRoute, ClubSearchRoute, firstClub, nextClub)

        openClubSearch(backStack)
        assertEquals(listOf<NavKey>(ClubStatsRoute, ClubSearchRoute), backStack)

        backStack.add(nextClub)
        openClubSearch(backStack)
        assertEquals(listOf<NavKey>(ClubStatsRoute, ClubSearchRoute), backStack)
    }

    @Test
    fun previouslyDuplicatedSearchEntriesAreRemovedWhenSearchingAgain() {
        val detail = ClubDetailsRoute("900", "common-gen4", "External FC")
        val backStack = mutableListOf<NavKey>(ClubStatsRoute, ClubSearchRoute, detail, ClubSearchRoute, detail)

        openClubSearch(backStack)
        assertEquals(listOf<NavKey>(ClubStatsRoute, ClubSearchRoute), backStack)
    }

    @Test
    fun searchingFromDetailsWithoutAnExistingSearchAddsOnlyOneEntry() {
        val detail = ClubDetailsRoute("900", "common-gen4", "External FC")
        val backStack = mutableListOf<NavKey>(ClubStatsRoute, detail)

        openClubSearch(backStack)
        assertEquals(listOf<NavKey>(ClubStatsRoute, detail, ClubSearchRoute), backStack)

        openClubSearch(backStack)
        assertEquals(listOf<NavKey>(ClubStatsRoute, detail, ClubSearchRoute), backStack)
    }

    @Test
    fun openingSearchFromTheTabRootDoesNotAddDuplicates() {
        val backStack = mutableListOf<NavKey>(ClubStatsRoute)
        openClubSearch(backStack)
        openClubSearch(backStack)
        assertEquals(listOf<NavKey>(ClubStatsRoute, ClubSearchRoute), backStack)
    }
}
