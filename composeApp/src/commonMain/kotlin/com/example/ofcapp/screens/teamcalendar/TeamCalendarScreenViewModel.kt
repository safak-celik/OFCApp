package com.example.ofcapp.screens.teamcalendar

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.base.BaseViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class TeamCalendarScreenViewModel(
    private val observeTeamCalendarEventsUseCase: ObserveTeamCalendarEventsUseCase,
    private val createTeamCalendarEventUseCase: CreateTeamCalendarEventUseCase,
    private val deleteTeamCalendarEventUseCase: DeleteTeamCalendarEventUseCase,
    private val toggleTeamCalendarReactionUseCase: ToggleTeamCalendarReactionUseCase,
) : BaseViewModel<TeamCalendarScreenViewState, TeamCalendarScreenEvent>(
    initialState = TeamCalendarScreenViewState(),
) {
    private var observeCustomEventsJob: Job? = null

    init {
        onEvent(TeamCalendarScreenEvent.Initialize)
    }

    override fun onEvent(event: TeamCalendarScreenEvent) {
        when (event) {
            TeamCalendarScreenEvent.Initialize -> {
                resolveHostStatus()
                observeCustomEvents()
            }

            TeamCalendarScreenEvent.Refresh -> {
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
                    copy(
                        isCreateDialogOpen = true,
                        createDraft = createDraft.copy(type = CalendarEventType.TRAINING),
                    )
                }
            }

            TeamCalendarScreenEvent.DismissCreateEventDialog -> {
                updateState { copy(isCreateDialogOpen = false) }
            }

            is TeamCalendarScreenEvent.SetDraftType -> {
                updateState { copy(createDraft = createDraft.copy(type = event.type)) }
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

    // ─── Observe Firestore custom events (real-time) ──────────────────────────

    private fun observeCustomEvents() {
        observeCustomEventsJob?.cancel()
        observeCustomEventsJob = viewModelScope.launch {
            observeTeamCalendarEventsUseCase().collect { result ->
                result
                    .onSuccess { docs ->
                        val events = docs.map { it.toUiModel() }
                        val sortedEvents = sortEvents(events)
                        updateState {
                            copy(
                                customEvents = sortedEvents,
                                allEvents = sortedEvents,
                                selectedDayEvents = sortedEvents.filter { it.date == selectedDate },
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
        updateState {
            copy(
                isCurrentUserHost = LoginSessionStore.currentSession?.isHost == true,
                isHostStatusResolved = true,
            )
        }
    }

    // ─── Mutations (delegated to Firebase) ───────────────────────────────────

    private fun createEventForSelectedDate() {
        if (!state.isCurrentUserHost) {
            updateState { copy(isCreateDialogOpen = false, errorMessage = "Nur der Host kann Events erstellen.") }
            return
        }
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
            toggleTeamCalendarReactionUseCase(eventId, TeamReactionType.LIKE)
                .onFailure { error ->
                    updateState { copy(errorMessage = error.message ?: "Like konnte nicht gespeichert werden.") }
                }
        }
    }

    private fun toggleDislike(eventId: String) {
        applyLocalReaction(eventId, TeamReactionType.DISLIKE)
        viewModelScope.launch {
            toggleTeamCalendarReactionUseCase(eventId, TeamReactionType.DISLIKE)
                .onFailure { error ->
                    updateState { copy(errorMessage = error.message ?: "Dislike konnte nicht gespeichert werden.") }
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
            val updatedEvents =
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
            val sortedEvents = sortEvents(updatedEvents)
            copy(
                customEvents = sortedEvents,
                allEvents = sortedEvents,
                selectedDayEvents = selectedDate?.let { date -> sortedEvents.filter { it.date == date } }.orEmpty(),
            )
        }
    }

    private fun deleteEvent(eventId: String) {
        viewModelScope.launch {
            deleteTeamCalendarEventUseCase(eventId)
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

private fun sortEvents(events: List<CalendarEventUiModel>): List<CalendarEventUiModel> = events
    .sortedWith(compareBy({ it.date }, { it.time }, { it.id }))

private fun List<CalendarEventParticipantUiModel>.toggle(actor: CalendarEventParticipantUiModel): List<CalendarEventParticipantUiModel> =
    if (any { it.userId == actor.userId }) {
        filterNot { it.userId == actor.userId }
    } else {
        this + actor
    }

private fun List<CalendarEventParticipantUiModel>.remove(actor: CalendarEventParticipantUiModel): List<CalendarEventParticipantUiModel> =
    filterNot { it.userId == actor.userId }
