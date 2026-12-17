package com.example.clubsrating.domain.model.config

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppVersionTest {
    @Test
    fun aLowerVersionIsBelowTheMinimum() {
        assertTrue(isAppVersionBelow(installed = "2.9.9", minimum = "2.10.0"))
    }

    @Test
    fun partsAreComparedAsNumbersNotAsText() {
        assertFalse(isAppVersionBelow(installed = "2.10.0", minimum = "2.9.9"))
    }

    @Test
    fun theSameVersionIsNotBelow() {
        assertFalse(isAppVersionBelow(installed = "2.10.0", minimum = "2.10.0"))
    }

    @Test
    fun aHigherVersionIsNotBelow() {
        assertFalse(isAppVersionBelow(installed = "3.0.0", minimum = "2.10.0"))
    }

    @Test
    fun missingPartsCountAsZero() {
        assertFalse(isAppVersionBelow(installed = "2.10", minimum = "2.10.0"))
        assertTrue(isAppVersionBelow(installed = "2.10", minimum = "2.10.1"))
    }

    @Test
    fun suffixesAreIgnored() {
        assertFalse(isAppVersionBelow(installed = "2.10.0", minimum = "2.10.0-beta"))
        assertTrue(isAppVersionBelow(installed = "2.9.9-beta", minimum = "2.10.0"))
    }

    @Test
    fun aBlankMinimumNeverForcesAnUpdate() {
        assertFalse(isAppVersionBelow(installed = "1.0.0", minimum = ""))
        assertFalse(isAppVersionBelow(installed = "1.0.0", minimum = "  "))
    }

    @Test
    fun anUnreadableMinimumNeverForcesAnUpdate() {
        assertFalse(isAppVersionBelow(installed = "1.0.0", minimum = "latest"))
        assertFalse(isAppVersionBelow(installed = "1.0.0", minimum = "2..0"))
    }

    @Test
    fun anUnreadableInstalledVersionNeverForcesAnUpdate() {
        assertFalse(isAppVersionBelow(installed = "unknown", minimum = "2.10.0"))
    }
}
