package com.example.clubsrating.application

import androidx.navigation3.runtime.NavKey
import com.example.clubsrating.feature.hosttour.presentation.HostTourDestination
import kotlin.test.Test
import kotlin.test.assertEquals

class HostTourNavigationTest {
    @Test
    fun everyDestinationIsReachedFromEveryOtherOne() {
        HostTourDestination.entries.forEach { from ->
            HostTourDestination.entries.forEach { to ->
                val stack = from.backStack().toMutableList()
                stack.showHostTourDestination(to)
                assertEquals(to.backStack(), stack, "$from -> $to")
            }
        }
    }

    @Test
    fun screensOpenedBeforeTheTourAreClosed() {
        val stack = mutableListOf<NavKey>(HomeScreenRoute, ProfileRoute, FeedbackRoute)
        stack.showHostTourDestination(HostTourDestination.SETTINGS)
        assertEquals(listOf<NavKey>(HomeScreenRoute, ProfileRoute), stack)
    }
}
