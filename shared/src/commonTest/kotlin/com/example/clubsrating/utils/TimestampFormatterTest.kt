package com.example.clubsrating.utils

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class TimestampFormatterTest {
    @Test
    fun formatsDateAndTimeInTheRequestedTimeZone() {
        val instant = Instant.parse("2026-10-23T19:15:00Z")

        assertEquals("23.10.2026 19:15", formatLocalDateTime(instant, TimeZone.UTC))
        assertEquals("23.10.2026 21:15", formatLocalDateTime(instant, TimeZone.of("Europe/Berlin")))
        assertEquals("23.10.2026 22:15", formatLocalDateTime(instant, TimeZone.of("Europe/Istanbul")))
    }

    @Test
    fun respectsWinterTimeAndLocalDateRollover() {
        val instant = Instant.parse("2026-12-31T23:05:00Z")

        assertEquals("01.01.2027 00:05", formatLocalDateTime(instant, TimeZone.of("Europe/Berlin")))
    }
}
