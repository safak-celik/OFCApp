package com.example.clubsrating.presentation.teamcalendar

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

internal object TeamCalendarPreviewData {
    val today = LocalDate(2026, 10, 28)
    val event = CalendarEventUiModel(
        id = "preview-event",
        type = CalendarEventType.LEAGUE_MATCH,
        date = today,
        time = LocalTime(20, 0),
        createdByUserId = "Alex",
        likes = listOf("Alex", "Sam").map { CalendarEventParticipantUiModel(it, it) },
        dislikes = listOf(CalendarEventParticipantUiModel("Jordan", "Jordan")),
    )
}
