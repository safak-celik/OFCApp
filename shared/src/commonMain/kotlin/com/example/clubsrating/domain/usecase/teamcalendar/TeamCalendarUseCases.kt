package com.example.clubsrating.domain.usecase.teamcalendar

import com.example.clubsrating.domain.model.teamcalendar.CalendarEventType
import com.example.clubsrating.domain.model.teamcalendar.TeamCalendarEvent
import com.example.clubsrating.domain.model.teamcalendar.TeamReactionType
import com.example.clubsrating.domain.repository.TeamCalendarRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

class ObserveTeamCalendarEventsUseCase(private val repository: TeamCalendarRepository) {
    operator fun invoke(): Flow<Result<List<TeamCalendarEvent>>> = repository.observeEvents()
}

class CreateTeamCalendarEventUseCase(private val repository: TeamCalendarRepository) {
    suspend operator fun invoke(
        type: CalendarEventType,
        date: LocalDate,
        hour: Int,
        minute: Int,
    ): Result<Unit> = repository.createEvent(type, date, hour, minute)
}

class DeleteTeamCalendarEventUseCase(private val repository: TeamCalendarRepository) {
    suspend operator fun invoke(eventId: String): Result<Unit> = repository.deleteEvent(eventId)
}

class ToggleTeamCalendarReactionUseCase(private val repository: TeamCalendarRepository) {
    suspend operator fun invoke(
        eventId: String,
        reaction: TeamReactionType,
    ): Result<Unit> = repository.toggleReaction(eventId, reaction)
}
