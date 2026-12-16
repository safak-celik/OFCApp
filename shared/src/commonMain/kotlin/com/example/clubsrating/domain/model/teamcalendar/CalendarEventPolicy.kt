package com.example.clubsrating.domain.model.teamcalendar

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

object CalendarEventPolicy {
    fun maxDate(today: LocalDate): LocalDate = today.plus(DatePeriod(months = 6))

    fun isValidDraft(
        date: LocalDate?,
        hour: Int,
        minute: Int,
        today: LocalDate,
    ): Boolean = date?.let { it in today..maxDate(today) } == true && hour in 0..23 && minute in 0..59
}
