package com.example.ofcapp.presentation.teamcalendar

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.domain.usecase.login.RestoreSessionUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import com.example.ofcapp.domain.model.teamcalendar.TeamCalendarEvent as DomainTeamCalendarEvent
import com.example.ofcapp.domain.model.teamcalendar.TeamReactionType as DomainTeamReactionType
import com.example.ofcapp.domain.usecase.teamcalendar.CreateTeamCalendarEventUseCase as DomainCreateTeamCalendarEventUseCase
import com.example.ofcapp.domain.usecase.teamcalendar.DeleteTeamCalendarEventUseCase as DomainDeleteTeamCalendarEventUseCase
import com.example.ofcapp.domain.usecase.teamcalendar.ObserveTeamCalendarEventsUseCase as DomainObserveTeamCalendarEventsUseCase
import com.example.ofcapp.domain.usecase.teamcalendar.ToggleTeamCalendarReactionUseCase as DomainToggleTeamCalendarReactionUseCase

class TeamCalendarScreenViewModel(
    private val restoreSessionUseCase: RestoreSessionUseCase,
    private val observeTeamCalendarEventsUseCase: DomainObserveTeamCalendarEventsUseCase,
    private val createTeamCalendarEventUseCase: DomainCreateTeamCalendarEventUseCase,
    private val deleteTeamCalendarEventUseCase: DomainDeleteTeamCalendarEventUseCase,
    private val toggleTeamCalendarReactionUseCase: DomainToggleTeamCalendarReactionUseCase,
) : BaseViewModel<TeamCalendarScreenViewState, TeamCalendarScreenEvent>(
    initialState = TeamCalendarScreenViewState(),
) {
    private var observeCustomEventsJob: Job? = null
    private var currentPlayerName: String? = null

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
        viewModelScope.launch {
            restoreSessionUseCase()
                .onSuccess { session ->
                    currentPlayerName = session?.playerName
                    updateState {
                        copy(
                            currentUserId = session?.playerName,
                            isCurrentUserHost = session?.isHost == true,
                            isHostStatusResolved = true,
                        )
                    }
                }
                .onFailure {
                    currentPlayerName = null
                    updateState {
                        copy(
                            currentUserId = null,
                            isCurrentUserHost = false,
                            isHostStatusResolved = true,
                        )
                    }
                }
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
            createTeamCalendarEventUseCase(draft.type.toDomain(), date, draft.hour, draft.minute)
                .onFailure { error ->
                    updateState { copy(errorMessage = error.message ?: "Event konnte nicht erstellt werden.") }
                }
        }
    }

    private fun toggleLike(eventId: String) {
        applyLocalReaction(eventId, TeamReactionType.LIKE)
        viewModelScope.launch {
            toggleTeamCalendarReactionUseCase(eventId, DomainTeamReactionType.LIKE)
                .onFailure { error ->
                    updateState { copy(errorMessage = error.message ?: "Like konnte nicht gespeichert werden.") }
                }
        }
    }

    private fun toggleDislike(eventId: String) {
        applyLocalReaction(eventId, TeamReactionType.DISLIKE)
        viewModelScope.launch {
            toggleTeamCalendarReactionUseCase(eventId, DomainTeamReactionType.DISLIKE)
                .onFailure { error ->
                    updateState { copy(errorMessage = error.message ?: "Dislike konnte nicht gespeichert werden.") }
                }
        }
    }

    private fun applyLocalReaction(
        eventId: String,
        reaction: TeamReactionType,
    ) {
        val playerName = currentPlayerName?.ifBlank { null } ?: return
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

private fun CalendarEventType.toDomain(): com.example.ofcapp.domain.model.teamcalendar.CalendarEventType =
    com.example.ofcapp.domain.model.teamcalendar.CalendarEventType.entries.firstOrNull { it.name == name }
        ?: com.example.ofcapp.domain.model.teamcalendar.CalendarEventType.TRAINING

private fun DomainTeamCalendarEvent.toUiModel(): CalendarEventUiModel = CalendarEventUiModel(
    id = id,
    type = CalendarEventType.entries.firstOrNull { it.name == type.name } ?: CalendarEventType.TRAINING,
    date = date,
    time = LocalTime(hour, minute),
    createdByUserId = createdByUserId,
    likes = likes.map { name -> CalendarEventParticipantUiModel(userId = name, userName = name) },
    dislikes = dislikes.map { name -> CalendarEventParticipantUiModel(userId = name, userName = name) },
)
