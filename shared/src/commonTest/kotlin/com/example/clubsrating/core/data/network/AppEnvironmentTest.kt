package com.example.clubsrating.core.data.network

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class AppEnvironmentTest {
    @AfterTest
    fun tearDown() {
        AppEnvironment.reset()
    }

    @Test
    fun withoutConfigurationEverythingPointsToProduction() {
        assertEquals("https://proclubs.ea.com/api/fc/clubs/matches", Endpoint.EA_CLUB_MATCHES)
        assertEquals("https://www.ea.com/de-de/games/ea-sports-fc/clubs/member-list", Endpoint.EA_MEMBER_LIST_PAGE)
        assertEquals("https://us-central1-ofcapp.cloudfunctions.net", Endpoint.CLOUD_FUNCTIONS_BASE_URL)
    }

    @Test
    fun theTestProjectReplacesEveryServer() {
        AppEnvironment.useTestProject("ofcapp-debug")
        val fake = "https://us-central1-ofcapp-debug.cloudfunctions.net/fakeEa"
        assertEquals("https://us-central1-ofcapp-debug.cloudfunctions.net", Endpoint.CLOUD_FUNCTIONS_BASE_URL)
        assertEquals("$fake/api/fc/clubs/matches", Endpoint.EA_CLUB_MATCHES)
        assertEquals("$fake/clubs/member-list", Endpoint.EA_MEMBER_LIST_PAGE)
        assertTrue(Endpoint.EA_CLUB_SEARCH_ENDPOINTS.all { it.startsWith("$fake/api/fc/") })
    }

    @Test
    fun theProductionProjectIsRejectedAsTestProject() {
        assertFailsWith<IllegalArgumentException> { AppEnvironment.useTestProject("ofcapp") }
    }
}
