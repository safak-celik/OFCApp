package com.example.clubsrating.feature.clubstats.presentation.search

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

sealed interface ClubLastActivity {
    data class Minutes(val count: Int) : ClubLastActivity

    data class Hours(val count: Int) : ClubLastActivity

    data object Yesterday : ClubLastActivity

    data class Days(val count: Int) : ClubLastActivity
}

fun getClubLastActivity(
    lastPlayedAt: Instant,
    now: Instant = Clock.System.now(),
    timeZone: TimeZone = TimeZone.currentSystemDefault(),
): ClubLastActivity {
    val daysAgo =
        now.toLocalDateTime(timeZone).date.toEpochDays() -
            lastPlayedAt.toLocalDateTime(timeZone).date.toEpochDays()

    if (daysAgo == 1L) return ClubLastActivity.Yesterday
    if (daysAgo >= 2L) return ClubLastActivity.Days(daysAgo.toInt())

    val elapsedMinutes = ((now.epochSeconds - lastPlayedAt.epochSeconds).coerceAtLeast(0) / 60).toInt()
    return if (elapsedMinutes < 60) {
        ClubLastActivity.Minutes(elapsedMinutes.coerceAtLeast(1))
    } else {
        ClubLastActivity.Hours(elapsedMinutes / 60)
    }
}
