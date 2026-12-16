package com.example.clubsrating.demo

import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.domain.model.teamcalendar.CalendarEventType
import com.example.clubsrating.domain.model.teamcalendar.TeamCalendarEvent
import com.example.clubsrating.domain.model.teamcalendar.TeamReactionType
import com.example.clubsrating.domain.repository.TeamCalendarRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class DemoCalendarRepository : TeamCalendarRepository {
    private val now = Clock.System.now()
    private val today = now.toLocalDateTime(TimeZone.currentSystemDefault()).date
    private val events = MutableStateFlow(
        listOf(
            TeamCalendarEvent(
                "demo-training", CalendarEventType.TRAINING, today.plus(DatePeriod(days = 1)), 20, 0,
                DemoTeam.HOST, now.toEpochMilliseconds(), DemoTeam.players.take(3), listOf(DemoTeam.players[3]),
            ),
            TeamCalendarEvent(
                "demo-match", CalendarEventType.LEAGUE_MATCH, today.plus(DatePeriod(days = 3)), 21, 0,
                DemoTeam.HOST, now.toEpochMilliseconds(), DemoTeam.players.drop(1).take(4), emptyList(),
            ),
        ),
    )
    private var nextId = 0

    override fun observeEvents(): Flow<Result<List<TeamCalendarEvent>>> = events.map { Result.success(it) }

    override suspend fun createEvent(
        type: CalendarEventType,
        date: LocalDate,
        hour: Int,
        minute: Int,
    ): Result<Unit> = runCatching {
        requireHost()
        val currentDate = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        require(date >= currentDate && hour in 0..23 && minute in 0..59) { "Ungültiger Termin." }
        val player = LoginSessionStore.currentPlayerName
        events.value += TeamCalendarEvent(
            "new-demo-${nextId++}", type, date, hour, minute, player,
            Clock.System.now().toEpochMilliseconds(), listOf(player), emptyList(),
        )
    }

    override suspend fun deleteEvent(eventId: String): Result<Unit> = runCatching {
        requireHost()
        require(events.value.any { it.id == eventId }) { "Event nicht gefunden." }
        events.value = events.value.filterNot { it.id == eventId }
    }

    override suspend fun toggleReaction(
        eventId: String,
        reaction: TeamReactionType,
    ): Result<Unit> = runCatching {
        require(DemoTeam.isSession) { "Keine aktive Session vorhanden." }
        require(events.value.any { it.id == eventId }) { "Event nicht gefunden." }
        val player = LoginSessionStore.currentPlayerName
        events.value = events.value.map { event ->
            if (event.id != eventId) {
                event
            } else {
                val likes = event.likes.toMutableSet()
                val dislikes = event.dislikes.toMutableSet()
                when (reaction) {
                    TeamReactionType.LIKE -> {
                        if (!likes.add(player)) likes.remove(player)
                        dislikes.remove(player)
                    }
                    TeamReactionType.DISLIKE -> {
                        if (!dislikes.add(player)) dislikes.remove(player)
                        likes.remove(player)
                    }
                }
                event.copy(likes = likes.toList(), dislikes = dislikes.toList())
            }
        }
    }
}
