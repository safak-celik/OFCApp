package com.example.clubsrating.utils

import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

object Time {
    val now: Instant
        get() = Clock.System.now()

    val timeZone = TimeZone.currentSystemDefault()

    val hours: Int
        get() = now.toLocalDateTime(timeZone).hour

    val minutes: Int
        get() = now.toLocalDateTime(timeZone).minute
}
