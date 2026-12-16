package com.example.clubsrating.domain.time

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

fun interface CalendarDateProvider {
    fun today(): LocalDate
}

object SystemCalendarDateProvider : CalendarDateProvider {
    override fun today(): LocalDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
}
