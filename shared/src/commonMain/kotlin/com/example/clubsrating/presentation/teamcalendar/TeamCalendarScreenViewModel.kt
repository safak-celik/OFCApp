package com.example.clubsrating.presentation.teamcalendar

import androidx.lifecycle.viewModelScope
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.calendar_create_error
import clubsrating.composeapp.generated.resources.calendar_delete_error
import clubsrating.composeapp.generated.resources.calendar_invalid_date
import clubsrating.composeapp.generated.resources.calendar_load_error
import clubsrating.composeapp.generated.resources.calendar_reaction_error
import clubsrating.composeapp.generated.resources.calendar_session_error
import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.AnalyticsParamKey
import com.example.clubsrating.analytics.AnalyticsParamValue
import com.example.clubsrating.analytics.TeamCalendarAnalyticsEvent
import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.domain.model.teamcalendar.CalendarExportPreparation
import com.example.clubsrating.domain.model.teamcalendar.TeamCalendarEvent
import com.example.clubsrating.domain.model.teamcalendar.TeamReactionType
import com.example.clubsrating.domain.model.teamcalendar.toggleTeamCalendarReaction
import com.example.clubsrating.domain.time.CalendarDateProvider
import com.example.clubsrating.domain.time.SystemCalendarDateProvider
import com.example.clubsrating.domain.usecase.login.RestoreSessionUseCase
import com.example.clubsrating.domain.usecase.teamcalendar.BuildCalendarExportUseCase
import com.example.clubsrating.domain.usecase.teamcalendar.CreateTeamCalendarEventUseCase
import com.example.clubsrating.domain.usecase.teamcalendar.DeleteTeamCalendarEventUseCase
import com.example.clubsrating.domain.usecase.teamcalendar.ObserveTeamCalendarEventsUseCase
import com.example.clubsrating.domain.usecase.teamcalendar.ToggleTeamCalendarReactionUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

class TeamCalendarScreenViewModel(
    private val restoreSessionUseCase: RestoreSessionUseCase,
    private val observeTeamCalendarEventsUseCase: ObserveTeamCalendarEventsUseCase,
    private val createTeamCalendarEventUseCase: CreateTeamCalendarEventUseCase,
    private val deleteTeamCalendarEventUseCase: DeleteTeamCalendarEventUseCase,
    private val toggleTeamCalendarReactionUseCase: ToggleTeamCalendarReactionUseCase,
    private val buildCalendarExportUseCase: BuildCalendarExportUseCase = BuildCalendarExportUseCase(),
    private val calendarDateProvider: CalendarDateProvider = SystemCalendarDateProvider,
    private val localHourProvider: () -> Int = {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).hour
    },
    private val invalidDateMessageProvider: suspend () -> String = {
        getString(Res.string.calendar_invalid_date)
    },
) : BaseViewModel<TeamCalendarScreenViewState, TeamCalendarScreenEvent>(
    initialState = TeamCalendarScreenViewState(),
) {
    private var observeEventsJob: Job? = null
    private var notificationEventJob: Job? = null
    val today get() = calendarDateProvider.today()

    init {
        onEvent(TeamCalendarScreenEvent.Initialize)
    }

    override fun onEvent(event: TeamCalendarScreenEvent) {
        when (event) {
            is TeamCalendarScreenEvent.OpenCreateEventSheet -> AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.CREATE_DIALOG_OPENED)
            is TeamCalendarScreenEvent.SetDraftDate -> AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.DATE_SELECTED)
            is TeamCalendarScreenEvent.ToggleLike -> AnalyticsManager.logEvent(
                TeamCalendarAnalyticsEvent.REACTION_TOGGLED,
                mapOf(AnalyticsParamKey.REACTION to AnalyticsParamValue.LIKE),
            )
            is TeamCalendarScreenEvent.ToggleDislike -> AnalyticsManager.logEvent(
                TeamCalendarAnalyticsEvent.REACTION_TOGGLED,
                mapOf(AnalyticsParamKey.REACTION to AnalyticsParamValue.DISLIKE),
            )
            TeamCalendarScreenEvent.ConfirmDeleteEvent -> AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.EVENT_DELETED)
            is TeamCalendarScreenEvent.ShowParticipants -> AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.PARTICIPANTS_DIALOG_OPENED)
            TeamCalendarScreenEvent.CreateEvent -> AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.EVENT_CREATE_CONFIRMED)
            is TeamCalendarScreenEvent.RequestCalendarExport -> AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.EXPORT_CLICKED)
            TeamCalendarScreenEvent.CalendarExportCompleted -> AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.EXPORT_SUCCEEDED)
            is TeamCalendarScreenEvent.CalendarExportFailed -> AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.EXPORT_FAILED)
            else -> Unit
        }
        when (event) {
            TeamCalendarScreenEvent.Initialize -> {
                resolveHostStatus()
                observeEvents()
            }
            TeamCalendarScreenEvent.Refresh -> observeEvents()
            is TeamCalendarScreenEvent.OpenDetails -> {
                notificationEventJob?.cancel()
                updateState { copy(detailsEventId = event.eventId, pendingNotificationEventId = null, notificationEventUnavailable = false) }
            }
            TeamCalendarScreenEvent.DismissDetails -> updateState { copy(detailsEventId = null) }
            is TeamCalendarScreenEvent.OpenNotificationEvent -> openNotificationEvent(event.eventId)
            TeamCalendarScreenEvent.ConsumeNotificationEventUnavailable -> updateState { copy(notificationEventUnavailable = false) }
            is TeamCalendarScreenEvent.OpenCreateEventSheet -> {
                if (state.isCurrentUserHost && !state.isCreating) {
                    updateState {
                        copy(
                            isCreateSheetOpen = true,
                            createDraft = CreateEventDraft(date = event.today, hour = localHourProvider()),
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
            is TeamCalendarScreenEvent.RequestCalendarExport -> prepareCalendarExport(event.eventId, event.title)
            TeamCalendarScreenEvent.CalendarExportCompleted -> updateState { copy(calendarExportRequest = null) }
            is TeamCalendarScreenEvent.CalendarExportFailed ->
                updateState { copy(calendarExportRequest = null, calendarExportError = event.reason) }
            TeamCalendarScreenEvent.DismissCalendarExportError -> updateState { copy(calendarExportError = null) }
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
                    resolveNotificationEvent()
                }.onFailure { error ->
                    val message = error.message ?: getString(Res.string.calendar_load_error)
                    updateState { copy(isLoading = false, loadErrorMessage = message) }
                }
            }
        }
    }

    private fun openNotificationEvent(eventId: String) {
        notificationEventJob?.cancel()
        updateState { copy(pendingNotificationEventId = eventId, detailsEventId = null, notificationEventUnavailable = false) }
        resolveNotificationEvent()
        if (state.pendingNotificationEventId == null) return
        notificationEventJob = viewModelScope.launch {
            delay(10_000.milliseconds)
            if (state.pendingNotificationEventId == eventId) {
                updateState { copy(notificationEventUnavailable = true) }
            }
        }
    }

    private fun resolveNotificationEvent() {
        val eventId = state.pendingNotificationEventId ?: return
        if (state.allEvents.none { it.id == eventId }) return
        notificationEventJob?.cancel()
        updateState { copy(pendingNotificationEventId = null, detailsEventId = eventId, notificationEventUnavailable = false) }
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
        val today = calendarDateProvider.today()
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
        val reactions = toggleTeamCalendarReaction(
            likes = previousEvent.likes.map { it.userId },
            dislikes = previousEvent.dislikes.map { it.userId },
            userId = playerName,
            reaction = reaction,
        )
        val updatedEvent = previousEvent.copy(
            likes = reactions.likes.map { CalendarEventParticipantUiModel(it, it) },
            dislikes = reactions.dislikes.map { CalendarEventParticipantUiModel(it, it) },
        )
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

    private fun prepareCalendarExport(
        eventId: String,
        title: String,
    ) {
        val event = state.allEvents.firstOrNull { it.id == eventId }?.toDomain()
        when (
            val result = buildCalendarExportUseCase(
                event = event,
                currentUserId = state.currentUserId,
                isReactionPending = eventId in state.pendingReactionIds,
                title = title,
                timeZone = TimeZone.currentSystemDefault(),
            )
        ) {
            is CalendarExportPreparation.Ready ->
                updateState { copy(calendarExportRequest = result.export, calendarExportError = null) }
            CalendarExportPreparation.Unavailable ->
                updateState { copy(calendarExportRequest = null, calendarExportError = CalendarExportFailure.UNAVAILABLE) }
            CalendarExportPreparation.InvalidLocalTime ->
                updateState { copy(calendarExportRequest = null, calendarExportError = CalendarExportFailure.INVALID_TIME) }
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

private fun CalendarEventType.toDomain(): com.example.clubsrating.domain.model.teamcalendar.CalendarEventType =
    com.example.clubsrating.domain.model.teamcalendar.CalendarEventType.valueOf(name)

private fun CalendarEventUiModel.toDomain(): TeamCalendarEvent = TeamCalendarEvent(
    id = id,
    type = com.example.clubsrating.domain.model.teamcalendar.CalendarEventType.valueOf(type.name),
    date = date,
    hour = time.hour,
    minute = time.minute,
    createdByUserId = createdByUserId,
    createdAtMs = 0L,
    likes = likes.map { it.userId },
    dislikes = dislikes.map { it.userId },
)

private fun TeamCalendarEvent.toUiModel(): CalendarEventUiModel = CalendarEventUiModel(
    id = id,
    type = CalendarEventType.valueOf(type.name),
    date = date,
    time = LocalTime(hour, minute),
    createdByUserId = createdByUserId,
    likes = likes.map { CalendarEventParticipantUiModel(userId = it, userName = it) },
    dislikes = dislikes.map { CalendarEventParticipantUiModel(userId = it, userName = it) },
)
