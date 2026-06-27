package com.example.ofcapp.screens.availability.teamcalendar

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.usecases.AvailabilitySession
import com.example.ofcapp.usecases.IsCurrentUserHostAvailabilityUseCase
import com.example.ofcapp.usecases.ObserveAvailabilityStateUseCase
import com.example.ofcapp.usecases.SubmitAvailabilityVoteUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

class TeamCalendarScreenViewModel(
    private val observeAvailabilityStateUseCase: ObserveAvailabilityStateUseCase,
    private val isCurrentUserHostAvailabilityUseCase: IsCurrentUserHostAvailabilityUseCase,
    private val observeTeamCalendarEventsUseCase: ObserveTeamCalendarEventsUseCase,
    private val createTeamCalendarEventUseCase: CreateTeamCalendarEventUseCase,
    private val deleteTeamCalendarEventUseCase: DeleteTeamCalendarEventUseCase,
    private val toggleTeamCalendarReactionUseCase: ToggleTeamCalendarReactionUseCase,
    private val submitAvailabilityVoteUseCase: SubmitAvailabilityVoteUseCase,
) : BaseViewModel<TeamCalendarScreenViewState, TeamCalendarScreenEvent>(
    initialState = TeamCalendarScreenViewState(),
) {
    private var observeAvailabilityJob: Job? = null
    private var observeCustomEventsJob: Job? = null

    init {
        onEvent(TeamCalendarScreenEvent.Initialize)
    }

    override fun onEvent(event: TeamCalendarScreenEvent) {
        when (event) {
            TeamCalendarScreenEvent.Initialize -> {
                resolveHostStatus()
                observeAvailabilityEvents()
                observeCustomEvents()
            }

            TeamCalendarScreenEvent.Refresh -> {
                observeAvailabilityEvents()
                observeCustomEvents()
            }

            is TeamCalendarScreenEvent.SelectDate -> {
                updateState {
                    if (event.date == selectedDate) {
                        copy(selectedDate = null, selectedDayEvents = emptyList())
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

            TeamCalendarScreenEvent.CreateEventForSelectedDate -> createEventForSelectedDate()

            is TeamCalendarScreenEvent.ToggleLike -> toggleLike(event.eventId)

            is TeamCalendarScreenEvent.ToggleDislike -> toggleDislike(event.eventId)

            is TeamCalendarScreenEvent.DeleteEvent -> deleteEvent(event.eventId)

            is TeamCalendarScreenEvent.ShowParticipants -> showParticipants(event.eventId, event.reaction)

            TeamCalendarScreenEvent.DismissParticipantsDialog -> {
                updateState { copy(participantsDialogTitle = null, participantsDialogNames = emptyList()) }
            }

            TeamCalendarScreenEvent.ConsumeError -> updateState { copy(errorMessage = null) }
        }
    }

    // ─── Observe availability session (read-only, mapped to UI) ──────────────

    private fun observeAvailabilityEvents() {
        observeAvailabilityJob?.cancel()
        observeAvailabilityJob = viewModelScope.launch {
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
                    .onFailure { error ->
                        updateState {
                            copy(
                                isLoading = false,
                                errorMessage = error.message ?: "Kalenderdaten konnten nicht geladen werden.",
                            )
                        }
                    }
            }
        }
    }

    // ─── Observe Firestore custom events (real-time) ──────────────────────────

    private fun observeCustomEvents() {
        observeCustomEventsJob?.cancel()
        observeCustomEventsJob = viewModelScope.launch {
            observeTeamCalendarEventsUseCase().collect { result ->
                result
                    .onSuccess { docs ->
                        val events = docs.map { it.toUiModel() }
                        updateState {
                            val merged = mergeEvents(events, availabilityEvents)
                            copy(
                                customEvents = events,
                                allEvents = merged,
                                selectedDayEvents = merged.filter { it.date == selectedDate },
                                isLoading = false,
                            )
                        }
                    }
                    .onFailure { error ->
                        updateState {
                            copy(errorMessage = error.message ?: "Ereignisse konnten nicht geladen werden.")
                        }
                    }
            }
        }
    }

    // ─── Host status ──────────────────────────────────────────────────────────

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

    // ─── Availability → UI ────────────────────────────────────────────────────

    private fun mapAvailabilityToCalendarEvents(session: AvailabilitySession): List<CalendarEventUiModel> {
        if (!session.isActive || session.roundId.isBlank()) return emptyList()
        val eventDate = Instant.fromEpochMilliseconds(session.scheduledDateMillis)
            .toLocalDateTime(TimeZone.currentSystemDefault())
            .date
        val likes = session.votes.filter { it.willPlay }
            .map { CalendarEventParticipantUiModel(userId = it.voterId, userName = it.playerName) }
        val dislikes = session.votes.filterNot { it.willPlay }
            .map { CalendarEventParticipantUiModel(userId = it.voterId, userName = it.playerName) }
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

    // ─── Mutations (delegated to Firebase) ───────────────────────────────────

    private fun createEventForSelectedDate() {
        val draft = state.createDraft
        val date = state.selectedDate ?: return
        viewModelScope.launch {
            updateState { copy(isCreateDialogOpen = false) }
            createTeamCalendarEventUseCase(draft.type, date, draft.hour, draft.minute)
                .onFailure { error ->
                    updateState { copy(errorMessage = error.message ?: "Event konnte nicht erstellt werden.") }
                }
        }
    }

    private fun toggleLike(eventId: String) {
        applyLocalReaction(eventId, TeamReactionType.LIKE)
        viewModelScope.launch {
            if (eventId.startsWith("availability_")) {
                submitAvailabilityVoteUseCase(true)
                    .onFailure { error ->
                        updateState { copy(errorMessage = error.message ?: "Vote konnte nicht gespeichert werden.") }
                    }
            } else {
                toggleTeamCalendarReactionUseCase(eventId, TeamReactionType.LIKE)
                    .onFailure { error ->
                        updateState { copy(errorMessage = error.message ?: "Like konnte nicht gespeichert werden.") }
                    }
            }
        }
    }

    private fun toggleDislike(eventId: String) {
        applyLocalReaction(eventId, TeamReactionType.DISLIKE)
        viewModelScope.launch {
            if (eventId.startsWith("availability_")) {
                submitAvailabilityVoteUseCase(false)
                    .onFailure { error ->
                        updateState { copy(errorMessage = error.message ?: "Vote konnte nicht gespeichert werden.") }
                    }
            } else {
                toggleTeamCalendarReactionUseCase(eventId, TeamReactionType.DISLIKE)
                    .onFailure { error ->
                        updateState { copy(errorMessage = error.message ?: "Dislike konnte nicht gespeichert werden.") }
                    }
            }
        }
    }

    private fun applyLocalReaction(
        eventId: String,
        reaction: TeamReactionType,
    ) {
        val playerName = LoginSessionStore.currentPlayerName.ifBlank { return }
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
                selectedDayEvents = selectedDate?.let { date -> merged.filter { it.date == date } }.orEmpty(),
            )
        }
    }

    private fun deleteEvent(eventId: String) {
        val isHost = state.isCurrentUserHost
        viewModelScope.launch {
            deleteTeamCalendarEventUseCase(eventId, isHost)
                .onFailure { error ->
                    updateState { copy(errorMessage = error.message ?: "Event konnte nicht gelöscht werden.") }
                }
        }
    }

    private fun showParticipants(
        eventId: String,
        reaction: TeamReactionType,
    ) {
        updateState {
            val event = allEvents.firstOrNull { it.id == eventId }
            val names = when (reaction) {
                TeamReactionType.LIKE -> event?.likes.orEmpty().map { it.userName }
                TeamReactionType.DISLIKE -> event?.dislikes.orEmpty().map { it.userName }
            }
            val title = when (reaction) {
                TeamReactionType.LIKE -> "Zusagen"
                TeamReactionType.DISLIKE -> "Absagen"
            }
            copy(participantsDialogTitle = title, participantsDialogNames = names)
        }
    }
}

// ─── Helpers ─────────────────────────────────────────────────────────────────

private fun allowedEventTypes(isHost: Boolean): List<CalendarEventType> =
    if (isHost) CalendarEventType.entries else CalendarEventType.entries.filterNot { it == CalendarEventType.STREAM }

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
