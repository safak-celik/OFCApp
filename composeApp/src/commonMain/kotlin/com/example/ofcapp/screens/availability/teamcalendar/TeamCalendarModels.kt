package com.example.ofcapp.screens.availability.teamcalendar

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

enum class CalendarEventType {
    STREAM,
    FRIENDLY_MATCH,
    TRAINING,
    LEAGUE_MATCH,
    PLAY_OFFS,
    TOURNAMENT,
}

data class CalendarEventParticipantUiModel(val userId: String, val userName: String)

data class CalendarEventUiModel(
    val id: String,
    val type: CalendarEventType,
    val date: LocalDate,
    val time: LocalTime,
    val createdByUserId: String,
    val likes: List<CalendarEventParticipantUiModel>,
    val dislikes: List<CalendarEventParticipantUiModel>,
)
