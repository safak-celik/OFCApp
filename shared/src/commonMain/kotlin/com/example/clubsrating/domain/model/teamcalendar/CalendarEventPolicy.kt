package com.example.clubsrating.domain.model.teamcalendar

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

object CalendarEventPolicy {
    fun maxDate(today: LocalDate): LocalDate = today.plus(DatePeriod(months = 6))

    /**
     * Events are stored without a time zone. One stays listed until its day is over on this device and in UTC, so
     * that a device which is ahead of the team does not hide it before it starts.
     */
    fun isListed(
        eventDate: LocalDate,
        now: Instant,
        deviceTimeZone: TimeZone,
    ): Boolean = eventDate >= minOf(now.toLocalDateTime(deviceTimeZone).date, now.toLocalDateTime(TimeZone.UTC).date)

    /**
     * Deleting cannot be undone, so it waits until the event's day is over in every time zone (the last one ends at
     * 12:00 UTC of the following day) and does not depend on the time zone of the host who happens to clean up.
     */
    fun isDeletable(
        eventDate: LocalDate,
        now: Instant,
    ): Boolean = eventDate < now.toLocalDateTime(TimeZone.UTC).date.minus(DatePeriod(days = 1))

    fun isValidDraft(
        date: LocalDate?,
        hour: Int,
        minute: Int,
        today: LocalDate,
    ): Boolean = date?.let { it in today..maxDate(today) } == true && hour in 0..23 && minute in 0..59
}
