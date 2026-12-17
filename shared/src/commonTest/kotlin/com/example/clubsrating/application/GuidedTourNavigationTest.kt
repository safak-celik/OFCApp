package com.example.clubsrating.application

import androidx.navigation3.runtime.NavKey
import com.example.clubsrating.feature.guidedtour.presentation.TourDestination
import kotlin.test.Test
import kotlin.test.assertEquals

class GuidedTourNavigationTest {
    @Test
    fun everyDestinationIsReachedFromEveryOtherOne() {
        // Every tab has its own back stack, so only destinations of the same tab follow each other on one stack.
        TourDestination.entries.forEach { from ->
            TourDestination.entries.filter { it.tab == from.tab }.forEach { to ->
                val stack = from.backStack().toMutableList()
                stack.showTourDestination(to)
                assertEquals(to.backStack(), stack, "$from -> $to")
            }
        }
    }

    @Test
    fun everyTabIsReachedByTheTours() {
        assertEquals(AppTab.entries.toSet(), TourDestination.entries.map { it.tab }.toSet())
    }

    @Test
    fun screensOpenedBeforeTheTourAreClosed() {
        val stack = mutableListOf<NavKey>(HomeScreenRoute, ProfileRoute, FeedbackRoute)
        stack.showTourDestination(TourDestination.SETTINGS)
        assertEquals(listOf<NavKey>(HomeScreenRoute, ProfileRoute), stack)
    }
}
