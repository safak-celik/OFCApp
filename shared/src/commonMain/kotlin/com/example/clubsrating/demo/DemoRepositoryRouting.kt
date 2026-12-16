package com.example.clubsrating.demo

import androidx.compose.runtime.snapshotFlow
import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.domain.model.teamcalendar.CalendarEventType
import com.example.clubsrating.domain.model.teamcalendar.TeamReactionType
import com.example.clubsrating.domain.repository.TeamCalendarRepository
import com.example.clubsrating.feature.poll.domain.repository.PollRepository
import com.example.clubsrating.feature.poll.domain.repository.PotdRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.datetime.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class RoutedPollRepository(private val real: PollRepository, private val demo: PollRepository) : PollRepository {
    private fun current() = if (DemoTeam.isSession) demo else real
    override suspend fun startPollAsHost(
        durationMs: Long,
        selectedParticipants: List<String>,
    ) = current().startPollAsHost(durationMs, selectedParticipants)
    override suspend fun submitRatings(ratingsMap: Map<String, Int>) = current().submitRatings(ratingsMap)
    override suspend fun endPoll() = current().endPoll()
    override suspend fun resetAllRatingsAsHost() = current().resetAllRatingsAsHost()
    override suspend fun hasUserVoted() = current().hasUserVoted()
    override suspend fun isCurrentUserHost() = current().isCurrentUserHost()
    override suspend fun loadCurrentPollSummary() = current().loadCurrentPollSummary()
    override suspend fun loadPlayerRatings(playerName: String) = current().loadPlayerRatings(playerName)
    override fun observePollState() = snapshotFlow { LoginSessionStore.currentSession }.flatMapLatest { session ->
        val club = session?.clubKey
        when {
            club == null -> emptyFlow()
            DemoTeam.isClub(club) -> demo.observePollState()
            else -> real.observePollState()
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class RoutedPotdRepository(private val real: PotdRepository, private val demo: PotdRepository) : PotdRepository {
    private fun current() = if (DemoTeam.isSession) demo else real
    override suspend fun startPotdAsHost(
        durationMs: Long,
        selectedParticipants: List<String>,
    ) = current().startPotdAsHost(durationMs, selectedParticipants)
    override suspend fun submitVote(selectedPlayerName: String) = current().submitVote(selectedPlayerName)
    override suspend fun endPotdAsHost() = current().endPotdAsHost()
    override suspend fun hasUserVoted() = current().hasUserVoted()
    override suspend fun isCurrentUserHost() = current().isCurrentUserHost()
    override suspend fun loadCurrentWinner() = current().loadCurrentWinner()
    override suspend fun loadPlayerPotdTitlesCount(playerName: String) = current().loadPlayerPotdTitlesCount(playerName)
    override fun observePotdState() = snapshotFlow { LoginSessionStore.currentSession }.flatMapLatest { session ->
        val club = session?.clubKey
        when {
            club == null -> emptyFlow()
            DemoTeam.isClub(club) -> demo.observePotdState()
            else -> real.observePotdState()
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class RoutedCalendarRepository(private val real: TeamCalendarRepository, private val demo: TeamCalendarRepository) : TeamCalendarRepository {
    private fun current() = if (DemoTeam.isSession) demo else real
    override fun observeEvents() = snapshotFlow { LoginSessionStore.currentSession }.flatMapLatest { session ->
        val club = session?.clubKey
        when {
            club == null -> emptyFlow()
            DemoTeam.isClub(club) -> demo.observeEvents()
            else -> real.observeEvents()
        }
    }
    override suspend fun createEvent(
        type: CalendarEventType,
        date: LocalDate,
        hour: Int,
        minute: Int,
    ) = current().createEvent(type, date, hour, minute)
    override suspend fun deleteEvent(eventId: String) = current().deleteEvent(eventId)
    override suspend fun toggleReaction(
        eventId: String,
        reaction: TeamReactionType,
    ) = current().toggleReaction(eventId, reaction)
}
