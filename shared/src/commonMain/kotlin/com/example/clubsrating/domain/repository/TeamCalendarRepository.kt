package com.example.clubsrating.domain.repository

import com.example.clubsrating.domain.model.teamcalendar.CalendarEventType
import com.example.clubsrating.domain.model.teamcalendar.TeamCalendarEvent
import com.example.clubsrating.domain.model.teamcalendar.TeamReactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface TeamCalendarRepository {
    fun observeEvents(): Flow<Result<List<TeamCalendarEvent>>>

    suspend fun createEvent(
        type: CalendarEventType,
        date: LocalDate,
        hour: Int,
        minute: Int,
    ): Result<Unit>

    suspend fun deleteEvent(eventId: String): Result<Unit>

    suspend fun toggleReaction(
        eventId: String,
        reaction: TeamReactionType,
    ): Result<Unit>
}
