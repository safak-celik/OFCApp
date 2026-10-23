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
}
