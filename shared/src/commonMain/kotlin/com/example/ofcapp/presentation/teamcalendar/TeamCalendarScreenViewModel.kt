package com.example.ofcapp.presentation.teamcalendar

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.domain.model.teamcalendar.TeamCalendarEvent
import com.example.ofcapp.domain.model.teamcalendar.TeamReactionType
import com.example.ofcapp.domain.usecase.login.RestoreSessionUseCase
import com.example.ofcapp.domain.usecase.teamcalendar.CreateTeamCalendarEventUseCase
import com.example.ofcapp.domain.usecase.teamcalendar.DeleteTeamCalendarEventUseCase
import com.example.ofcapp.domain.usecase.teamcalendar.ObserveTeamCalendarEventsUseCase
import com.example.ofcapp.domain.usecase.teamcalendar.ToggleTeamCalendarReactionUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.calendar_create_error
import ofcapp.composeapp.generated.resources.calendar_delete_error
import ofcapp.composeapp.generated.resources.calendar_invalid_date
import ofcapp.composeapp.generated.resources.calendar_load_error
import ofcapp.composeapp.generated.resources.calendar_reaction_error
import ofcapp.composeapp.generated.resources.calendar_session_error
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock

class TeamCalendarScreenViewModel(
    private val restoreSessionUseCase: RestoreSessionUseCase,
    private val observeTeamCalendarEventsUseCase: ObserveTeamCalendarEventsUseCase,
    private val createTeamCalendarEventUseCase: CreateTeamCalendarEventUseCase,
    private val deleteTeamCalendarEventUseCase: DeleteTeamCalendarEventUseCase,
    private val toggleTeamCalendarReactionUseCase: ToggleTeamCalendarReactionUseCase,
    private val invalidDateMessageProvider: suspend () -> String = {
        getString(Res.string.calendar_invalid_date)
    },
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
                observeEvents()
            }
            TeamCalendarScreenEvent.Refresh -> observeEvents()
            is TeamCalendarScreenEvent.OpenCreateEventSheet -> {
                if (state.isCurrentUserHost && !state.isCreating) {
                    updateState {
                        copy(
                            isCreateSheetOpen = true,
                            createDraft = CreateEventDraft(date = event.today),
                            createErrorMessage = null,
                        )
                    }
                }
            }
            TeamCalendarScreenEvent.DismissCreateEventSheet -> {
                if (!state.isCreating) updateState { copy(isCreateSheetOpen = false, createErrorMessage = null) }
            }
            is TeamCalendarScreenEvent.SetDraftDate -> updateDraft { copy(date = event.date) }
            is TeamCalendarScreenEvent.SetDraftType -> updateDraft { copy(type = event.type) }
            is TeamCalendarScreenEvent.SetDraftHour -> updateDraft { copy(hour = event.hour.coerceIn(0, 23)) }
            is TeamCalendarScreenEvent.SetDraftMinute -> updateDraft { copy(minute = event.minute.coerceIn(0, 59)) }
            TeamCalendarScreenEvent.CreateEvent -> createEvent()
            is TeamCalendarScreenEvent.ToggleLike -> toggleReaction(event.eventId, TeamReactionType.LIKE)
            is TeamCalendarScreenEvent.ToggleDislike -> toggleReaction(event.eventId, TeamReactionType.DISLIKE)
            is TeamCalendarScreenEvent.DeleteEvent -> {
                if (state.isCurrentUserHost && !state.isDeleting) updateState { copy(pendingDeletionId = event.eventId) }
            }
            TeamCalendarScreenEvent.ConfirmDeleteEvent -> deleteEvent()
            TeamCalendarScreenEvent.DismissDeleteEvent -> {
                if (!state.isDeleting) updateState { copy(pendingDeletionId = null) }
            }
            is TeamCalendarScreenEvent.ShowParticipants -> updateState { copy(participantsEventId = event.eventId) }
            TeamCalendarScreenEvent.DismissParticipantsDialog -> updateState { copy(participantsEventId = null) }
            TeamCalendarScreenEvent.ConsumeError -> updateState { copy(errorMessage = null) }
        }
    }

    private fun updateDraft(transform: CreateEventDraft.() -> CreateEventDraft) {
        if (!state.isCreating) updateState { copy(createDraft = createDraft.transform(), createErrorMessage = null) }
    }

    private fun observeEvents() {
        observeEventsJob?.cancel()
        updateState { copy(isLoading = allEvents.isEmpty(), loadErrorMessage = null) }
        observeEventsJob = viewModelScope.launch {
            observeTeamCalendarEventsUseCase().collect { result ->
                result.onSuccess { events ->
                    updateState {
                        val previousEvents = allEvents.associateBy { it.id }
                        val updatedEvents = sortCalendarEvents(
                            events.map { event ->
                                val updated = event.toUiModel()
                                previousEvents[event.id]?.takeIf { it == updated } ?: updated
                            },
                        )
                        copy(
                            allEvents = if (updatedEvents == allEvents) allEvents else updatedEvents,
                            isLoading = false,
                            loadErrorMessage = null,
                        )
                    }
                }.onFailure { error ->
                    val message = error.message ?: getString(Res.string.calendar_load_error)
                    updateState { copy(isLoading = false, loadErrorMessage = message) }
                }
            }
        }
    }

    private fun resolveHostStatus() {
        viewModelScope.launch {
            restoreSessionUseCase()
                .onSuccess { session ->
                    updateState {
                        copy(
                            currentUserId = session?.playerName,
                            isCurrentUserHost = session?.isHost == true,
                            isHostStatusResolved = true,
                        )
                    }
                }
                .onFailure { error ->
                    val message = error.message ?: getString(Res.string.calendar_session_error)
                    updateState { copy(isHostStatusResolved = true, errorMessage = message) }
                }
        }
    }

    private fun createEvent() {
        if (!state.isCurrentUserHost || !state.isCreateSheetOpen || state.isCreating) return
        val draft = state.createDraft
        val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
        if (!draft.isValid(today)) {
            viewModelScope.launch {
                val message = invalidDateMessageProvider()
                updateState { copy(createErrorMessage = message) }
            }
            return
        }
        val date = requireNotNull(draft.date)
        updateState { copy(isCreating = true, createErrorMessage = null) }
        viewModelScope.launch {
            createTeamCalendarEventUseCase(draft.type.toDomain(), date, draft.hour, draft.minute)
                .onSuccess { updateState { copy(isCreating = false, isCreateSheetOpen = false, createDraft = CreateEventDraft()) } }
                .onFailure { error ->
                    val message = error.message ?: getString(Res.string.calendar_create_error)
                    updateState { copy(isCreating = false, createErrorMessage = message) }
                }
        }
    }

    private fun toggleReaction(
        eventId: String,
        reaction: TeamReactionType,
    ) {
        val playerName = state.currentUserId?.ifBlank { null } ?: return
        if (eventId in state.pendingReactionIds) return
        val previousEvent = state.allEvents.firstOrNull { it.id == eventId } ?: return
        val actor = CalendarEventParticipantUiModel(userId = playerName, userName = playerName)
        val updatedEvent = when (reaction) {
            TeamReactionType.LIKE -> previousEvent.copy(likes = previousEvent.likes.toggle(actor), dislikes = previousEvent.dislikes.remove(actor))
            TeamReactionType.DISLIKE -> previousEvent.copy(likes = previousEvent.likes.remove(actor), dislikes = previousEvent.dislikes.toggle(actor))
        }
        updateState {
            copy(
                allEvents = allEvents.map { if (it.id == eventId) updatedEvent else it },
                pendingReactionIds = pendingReactionIds + eventId,
            )
        }
        viewModelScope.launch {
            toggleTeamCalendarReactionUseCase(eventId, reaction)
                .onFailure { error ->
                    val message = error.message ?: getString(Res.string.calendar_reaction_error)
                    updateState {
                        copy(allEvents = allEvents.map { if (it.id == eventId) previousEvent else it }, errorMessage = message)
                    }
                    observeEvents()
                }
            updateState { copy(pendingReactionIds = pendingReactionIds - eventId) }
        }
    }

    private fun deleteEvent() {
        if (!state.isCurrentUserHost || state.isDeleting) return
        val eventId = state.pendingDeletionId ?: return
        updateState { copy(isDeleting = true) }
        viewModelScope.launch {
            deleteTeamCalendarEventUseCase(eventId)
                .onSuccess { updateState { copy(isDeleting = false, pendingDeletionId = null) } }
                .onFailure { error ->
                    val message = error.message ?: getString(Res.string.calendar_delete_error)
                    updateState { copy(isDeleting = false, pendingDeletionId = null, errorMessage = message) }
                }
        }
    }
}

private fun List<CalendarEventParticipantUiModel>.toggle(actor: CalendarEventParticipantUiModel): List<CalendarEventParticipantUiModel> =
    if (any { it.userId == actor.userId }) remove(actor) else this + actor

private fun List<CalendarEventParticipantUiModel>.remove(actor: CalendarEventParticipantUiModel): List<CalendarEventParticipantUiModel> =
    filterNot { it.userId == actor.userId }

private fun CalendarEventType.toDomain(): com.example.ofcapp.domain.model.teamcalendar.CalendarEventType =
    com.example.ofcapp.domain.model.teamcalendar.CalendarEventType.valueOf(name)

private fun TeamCalendarEvent.toUiModel(): CalendarEventUiModel = CalendarEventUiModel(
    id = id,
    type = CalendarEventType.valueOf(type.name),
    date = date,
    time = LocalTime(hour, minute),
    createdByUserId = createdByUserId,
    likes = likes.map { CalendarEventParticipantUiModel(userId = it, userName = it) },
    dislikes = dislikes.map { CalendarEventParticipantUiModel(userId = it, userName = it) },
)
