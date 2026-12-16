package com.example.clubsrating.feature.clubstats.presentation.search

import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class ClubLastActivityTest {
    private val now = Instant.parse("2026-03-15T12:00:00Z")

    @Test
    fun formatsActivityAgeInMinutesHoursAndCalendarDays() {
        assertEquals(
            ClubLastActivity.Minutes(30),
            getClubLastActivity(Instant.parse("2026-03-15T11:30:00Z"), now, TimeZone.UTC),
        )
        assertEquals(
            ClubLastActivity.Minutes(59),
            getClubLastActivity(Instant.parse("2026-03-15T11:01:00Z"), now, TimeZone.UTC),
        )
        assertEquals(
            ClubLastActivity.Hours(1),
            getClubLastActivity(Instant.parse("2026-03-15T10:59:00Z"), now, TimeZone.UTC),
        )
        assertEquals(
            ClubLastActivity.Hours(2),
            getClubLastActivity(Instant.parse("2026-03-15T09:01:00Z"), now, TimeZone.UTC),
        )
        assertEquals(
            ClubLastActivity.Yesterday,
            getClubLastActivity(Instant.parse("2026-03-14T01:00:00Z"), now, TimeZone.UTC),
        )
        assertEquals(
            ClubLastActivity.Days(2),
            getClubLastActivity(Instant.parse("2026-03-13T23:59:00Z"), now, TimeZone.UTC),
        )
        assertEquals(
            ClubLastActivity.Days(4),
            getClubLastActivity(Instant.parse("2026-03-11T12:00:00Z"), now, TimeZone.UTC),
        )
    }
}
