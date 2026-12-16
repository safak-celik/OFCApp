package com.example.clubsrating.domain.model.teamcalendar

import kotlinx.datetime.LocalDate

enum class CalendarEventType {
    STREAM,
    FRIENDLY_MATCH,
    TRAINING,
    LEAGUE_MATCH,
    PLAY_OFFS,
    TOURNAMENT,
}

enum class TeamReactionType {
    LIKE,
    DISLIKE,
}

data class TeamCalendarEvent(
    val id: String,
    val type: CalendarEventType,
    val date: LocalDate,
    val hour: Int,
    val minute: Int,
    val createdByUserId: String,
    val createdAtMs: Long,
    val likes: List<String>,
    val dislikes: List<String>,
)
