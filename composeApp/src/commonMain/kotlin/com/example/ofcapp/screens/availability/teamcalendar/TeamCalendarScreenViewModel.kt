package com.example.ofcapp.screens.availability.teamcalendar

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.usecases.AvailabilitySession
import com.example.ofcapp.usecases.IsCurrentUserHostAvailabilityUseCase
import com.example.ofcapp.usecases.ObserveAvailabilityStateUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

class TeamCalendarScreenViewModel(
    private val observeAvailabilityStateUseCase: ObserveAvailabilityStateUseCase,
    private val isCurrentUserHostAvailabilityUseCase: IsCurrentUserHostAvailabilityUseCase,
) : BaseViewModel<TeamCalendarScreenViewState, TeamCalendarScreenEvent>(
    initialState = TeamCalendarScreenViewState(),
) {
    private var observeEventsJob: Job? = null

    init {
        onEvent(TeamCalendarScreenEvent.Initialize)
    }

    override fun onEvent(event: TeamCalendarScreenEvent) {
        when (event) {
            TeamCalendarScreenEvent.Initialize -> {
                resolveHostStatus()
                observeCalendarEvents()
            }

            TeamCalendarScreenEvent.Refresh -> observeCalendarEvents()

            is TeamCalendarScreenEvent.SelectDate -> {
                updateState {
                    if (event.date == selectedDate) {
                        // zweiter Klick → Datum abwählen und Liste einklappen
                        copy(
                            selectedDate = null,
                            selectedDayEvents = emptyList(),
                        )
                    } else {
                        copy(
                            selectedDate = event.date,
                            selectedDayEvents = allEvents.filter { it.date == event.date },
                        )
                    }
                }
            }

            TeamCalendarScreenEvent.OpenCreateEventDialog -> {
                updateState {
                    val defaultType = allowedCreateEventTypes.firstOrNull() ?: CalendarEventType.TRAINING
                    copy(
                        isCreateDialogOpen = true,
                        createDraft = createDraft.copy(type = defaultType),
                    )
                }
            }

            TeamCalendarScreenEvent.DismissCreateEventDialog -> {
                updateState { copy(isCreateDialogOpen = false) }
            }

            is TeamCalendarScreenEvent.SetDraftType -> {
                updateState {
                    val safeType = if (event.type in allowedCreateEventTypes) event.type else createDraft.type
                    copy(createDraft = createDraft.copy(type = safeType))
                }
            }

            is TeamCalendarScreenEvent.SetDraftHour -> {
                updateState { copy(createDraft = createDraft.copy(hour = event.hour.coerceIn(0, 23))) }
            }

            is TeamCalendarScreenEvent.SetDraftMinute -> {
                updateState { copy(createDraft = createDraft.copy(minute = event.minute.coerceIn(0, 59))) }
            }

            TeamCalendarScreenEvent.CreateEventForSelectedDate -> {
                createEventForSelectedDate()
            }

            is TeamCalendarScreenEvent.ToggleLike -> {
                toggleReaction(event.eventId, TeamReactionType.LIKE)
            }

            is TeamCalendarScreenEvent.ToggleDislike -> {
                toggleReaction(event.eventId, TeamReactionType.DISLIKE)
            }

            is TeamCalendarScreenEvent.DeleteEvent -> {
                deleteEvent(event.eventId)
            }

            is TeamCalendarScreenEvent.ShowParticipants -> {
                showParticipants(event.eventId, event.reaction)
            }

            TeamCalendarScreenEvent.DismissParticipantsDialog -> {
                updateState {
                    copy(
                        participantsDialogTitle = null,
                        participantsDialogNames = emptyList(),
                    )
                }
            }

            TeamCalendarScreenEvent.ConsumeError -> {
                updateState { copy(errorMessage = null) }
            }
        }
    }

    private fun observeCalendarEvents() {
        observeEventsJob?.cancel()
        observeEventsJob =
            viewModelScope.launch {
                observeAvailabilityStateUseCase().collect { result ->
                    result
                        .onSuccess { session ->
                            val events = mapAvailabilityToCalendarEvents(session)
                            updateState {
                                val merged = mergeEvents(customEvents, events)
                                copy(
                                    availabilityEvents = events,
                                    allEvents = merged,
                                    selectedDayEvents = merged.filter { it.date == selectedDate },
                                    isLoading = false,
                                    errorMessage = null,
                                )
                            }
                        }
                        .onFailure { throwable ->
                            updateState {
                                copy(
                                    isLoading = false,
                                    errorMessage = throwable.message ?: "Kalenderdaten konnten nicht geladen werden.",
                                )
                            }
                        }
                }
            }
    }

    private fun resolveHostStatus() {
        viewModelScope.launch {
            isCurrentUserHostAvailabilityUseCase()
                .onSuccess { isHost ->
                    updateState {
                        copy(
                            isCurrentUserHost = isHost,
                            isHostStatusResolved = true,
                            allowedCreateEventTypes = allowedEventTypes(isHost),
                        )
                    }
                }
                .onFailure {
                    updateState {
                        copy(
                            isCurrentUserHost = false,
                            isHostStatusResolved = true,
                            allowedCreateEventTypes = allowedEventTypes(false),
                        )
                    }
                }
        }
    }

    private fun mapAvailabilityToCalendarEvents(session: AvailabilitySession): List<CalendarEventUiModel> {
        if (!session.isActive || session.roundId.isBlank()) return emptyList()

        val eventDate = Instant.fromEpochMilliseconds(session.scheduledDateMillis)
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .date

        val likes =
            session.votes
                .filter { it.willPlay }
                .map { vote -> CalendarEventParticipantUiModel(userId = vote.voterId, userName = vote.playerName) }

        val dislikes =
            session.votes
                .filterNot { it.willPlay }
                .map { vote -> CalendarEventParticipantUiModel(userId = vote.voterId, userName = vote.playerName) }

        return listOf(
            CalendarEventUiModel(
                id = "availability_${session.roundId}",
                type = CalendarEventType.TRAINING,
                date = eventDate,
                time = LocalTime(session.scheduledHour, session.scheduledMinute),
                createdByUserId = "SYSTEM_AVAILABILITY",
                likes = likes,
                dislikes = dislikes,
            ),
        )
    }

    private fun createEventForSelectedDate() {
        val playerName = LoginSessionStore.currentPlayerName.ifBlank { "Unbekannt" }
        val player = CalendarEventParticipantUiModel(userId = playerName, userName = playerName)

        updateState {
            val targetDate = selectedDate ?: return@updateState this
            val createdEvent =
                CalendarEventUiModel(
                    id = "custom_${Clock.System.now().toEpochMilliseconds()}",
                    type = createDraft.type,
                    date = targetDate,
                    time = LocalTime(hour = createDraft.hour, minute = createDraft.minute),
                    createdByUserId = playerName,
                    likes = listOf(player),
                    dislikes = emptyList(),
                )
            val updatedCustomEvents = (customEvents + createdEvent).sortedWith(compareBy({ it.date }, { it.time }, { it.id }))
            val merged = mergeEvents(updatedCustomEvents, availabilityEvents)
            copy(
                customEvents = updatedCustomEvents,
                allEvents = merged,
                selectedDayEvents = merged.filter { it.date == targetDate },
                isCreateDialogOpen = false,
            )
        }
    }

    private fun toggleReaction(
        eventId: String,
        reaction: TeamReactionType,
    ) {
        val playerName = LoginSessionStore.currentPlayerName.ifBlank { "Unbekannt" }
        val actor = CalendarEventParticipantUiModel(userId = playerName, userName = playerName)

        updateState {
            val updatedCustomEvents =
                customEvents.map { event ->
                    if (event.id != eventId) return@map event
                    when (reaction) {
                        TeamReactionType.LIKE -> event.copy(
                            likes = event.likes.toggle(actor),
                            dislikes = event.dislikes.remove(actor),
                        )

                        TeamReactionType.DISLIKE -> event.copy(
                            likes = event.likes.remove(actor),
                            dislikes = event.dislikes.toggle(actor),
                        )
                    }
                }

            val updatedAvailabilityEvents =
                availabilityEvents.map { event ->
                    if (event.id != eventId) return@map event
                    when (reaction) {
                        TeamReactionType.LIKE -> event.copy(
                            likes = event.likes.toggle(actor),
                            dislikes = event.dislikes.remove(actor),
                        )

                        TeamReactionType.DISLIKE -> event.copy(
                            likes = event.likes.remove(actor),
                            dislikes = event.dislikes.toggle(actor),
                        )
                    }
                }

            val merged = mergeEvents(updatedCustomEvents, updatedAvailabilityEvents)
            copy(
                customEvents = updatedCustomEvents,
                availabilityEvents = updatedAvailabilityEvents,
                allEvents = merged,
                selectedDayEvents = merged.filter { it.date == selectedDate },
            )
        }
    }

    private fun showParticipants(
        eventId: String,
        reaction: TeamReactionType,
    ) {
        updateState {
            val event = allEvents.firstOrNull { it.id == eventId }
            val names =
                when (reaction) {
                    TeamReactionType.LIKE -> event?.likes.orEmpty().map { it.userName }
                    TeamReactionType.DISLIKE -> event?.dislikes.orEmpty().map { it.userName }
                }
            val title =
                when (reaction) {
                    TeamReactionType.LIKE -> "Zusagen"
                    TeamReactionType.DISLIKE -> "Absagen"
                }
            copy(
                participantsDialogTitle = title,
                participantsDialogNames = names,
            )
        }
    }

    private fun deleteEvent(eventId: String) {
        val currentUserId = LoginSessionStore.currentPlayerName.ifBlank { return }
        updateState {
            val targetEvent = allEvents.firstOrNull { it.id == eventId } ?: return@updateState this
            val canDelete = isCurrentUserHost || targetEvent.createdByUserId == currentUserId
            if (!canDelete) {
                return@updateState copy(errorMessage = "Du kannst nur deine eigenen Eintraege loeschen.")
            }

            val updatedCustomEvents = customEvents.filterNot { it.id == eventId }
            val updatedAvailabilityEvents = availabilityEvents.filterNot { it.id == eventId }
            val merged = mergeEvents(updatedCustomEvents, updatedAvailabilityEvents)
            copy(
                customEvents = updatedCustomEvents,
                availabilityEvents = updatedAvailabilityEvents,
                allEvents = merged,
                selectedDayEvents = selectedDate?.let { date -> merged.filter { it.date == date } }.orEmpty(),
                errorMessage = null,
            )
        }
    }
}

private fun allowedEventTypes(isHost: Boolean): List<CalendarEventType> = if (isHost) {
    CalendarEventType.entries
} else {
    CalendarEventType.entries.filterNot { it == CalendarEventType.STREAM }
}

private fun mergeEvents(
    customEvents: List<CalendarEventUiModel>,
    availabilityEvents: List<CalendarEventUiModel>,
): List<CalendarEventUiModel> = (customEvents + availabilityEvents)
    .sortedWith(compareBy<CalendarEventUiModel>({ it.date }, { it.time }, { it.id }))

private fun List<CalendarEventParticipantUiModel>.toggle(actor: CalendarEventParticipantUiModel): List<CalendarEventParticipantUiModel> =
    if (any { it.userId == actor.userId }) {
        filterNot { it.userId == actor.userId }
    } else {
        this + actor
    }

private fun List<CalendarEventParticipantUiModel>.remove(actor: CalendarEventParticipantUiModel): List<CalendarEventParticipantUiModel> =
    filterNot { it.userId == actor.userId }
