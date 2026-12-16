package com.example.clubsrating.presentation.whatsnew

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CompareVersionsTest {
    @Test
    fun partsAreComparedAsNumbersAndNotAsText() {
        assertTrue(compareVersions("2.10.0", "2.9.0") > 0)
        assertTrue(compareVersions("10.0.0", "9.9.9") > 0)
    }

    @Test
    fun theFirstDifferingPartDecides() {
        assertTrue(compareVersions("3.0.0", "2.99.99") > 0)
        assertTrue(compareVersions("2.1.9", "2.2.0") < 0)
    }

    @Test
    fun missingPartsCountAsZero() {
        assertEquals(0, compareVersions("3", "3.0.0"))
        assertTrue(compareVersions("3.0.1", "3.0") > 0)
    }

    @Test
    fun anEmptyVersionIsOlderThanAnyRelease() {
        assertTrue(compareVersions("0.0.1", "") > 0)
    }

    @Test
    fun partsThatAreNoNumbersCountAsZero() {
        assertEquals(0, compareVersions("3.beta", "3.0"))
    }
}
