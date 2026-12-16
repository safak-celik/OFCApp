package com.example.clubsrating.presentation.teamcalendar

import androidx.lifecycle.ViewModelStore
import com.example.clubsrating.analytics.AnalyticsRecorder
import com.example.clubsrating.analytics.TeamCalendarAnalyticsEvent
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.domain.model.auth.LoginSession
import com.example.clubsrating.domain.model.teamcalendar.CalendarEventType
import com.example.clubsrating.domain.model.teamcalendar.TeamCalendarEvent
import com.example.clubsrating.domain.model.teamcalendar.TeamReactionType
import com.example.clubsrating.domain.repository.LoginRepository
import com.example.clubsrating.domain.repository.TeamCalendarRepository
import com.example.clubsrating.domain.time.CalendarDateProvider
import com.example.clubsrating.domain.usecase.login.RestoreSessionUseCase
import com.example.clubsrating.domain.usecase.teamcalendar.CreateTeamCalendarEventUseCase
import com.example.clubsrating.domain.usecase.teamcalendar.DeleteTeamCalendarEventUseCase
import com.example.clubsrating.domain.usecase.teamcalendar.ObserveTeamCalendarEventsUseCase
import com.example.clubsrating.domain.usecase.teamcalendar.ToggleTeamCalendarReactionUseCase
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TeamCalendarScreenViewModelTest {
    private val viewModels = ViewModelStore()
    private val today = LocalDate(2026, 10, 28)
    private val repository = FakeCalendarRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        viewModels.clear()
        Dispatchers.resetMain()
    }

    @Test
    fun userActionsAndExportResultsAreTrackedWithoutEventDetails() = runTest {
        val recorder = AnalyticsRecorder()
        try {
            val viewModel = viewModel()
            advanceUntilIdle()
            viewModel.onEvent(TeamCalendarScreenEvent.ToggleLike("private-id"))
            viewModel.onEvent(TeamCalendarScreenEvent.ToggleDislike("private-id"))
            viewModel.onEvent(TeamCalendarScreenEvent.RequestCalendarExport("private-id", "private-title"))
            viewModel.onEvent(TeamCalendarScreenEvent.CalendarExportCompleted)
            viewModel.onEvent(TeamCalendarScreenEvent.CalendarExportFailed(CalendarExportFailure.UNAVAILABLE))
            assertEquals(
                listOf<Pair<String, Map<String, Any>?>>(
                    TeamCalendarAnalyticsEvent.REACTION_TOGGLED.value to mapOf("reaction" to "like"),
                    TeamCalendarAnalyticsEvent.REACTION_TOGGLED.value to mapOf("reaction" to "dislike"),
                    TeamCalendarAnalyticsEvent.EXPORT_CLICKED.value to null,
                    TeamCalendarAnalyticsEvent.EXPORT_SUCCEEDED.value to null,
                    TeamCalendarAnalyticsEvent.EXPORT_FAILED.value to null,
                ),
                recorder.events,
            )
        } finally {
            recorder.restore()
        }
    }

    @Test
    fun hostCanOpenCreationWithoutSelectingADateOnTheScreen() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        assertTrue(viewModel.state.isCurrentUserHost)
        viewModel.onEvent(TeamCalendarScreenEvent.OpenCreateEventSheet(today))
        assertTrue(viewModel.state.isCreateSheetOpen)
        assertEquals(CreateEventDraft(date = today, hour = 9), viewModel.state.createDraft)
        viewModel.onEvent(TeamCalendarScreenEvent.SetDraftHour(17))
        viewModel.onEvent(TeamCalendarScreenEvent.SetDraftDate(today.plus(DatePeriod(days = 1))))
        assertEquals(17, viewModel.state.createDraft.hour)
    }

    @Test
    fun playerCannotOpenCreateOrDeleteEvents() = runTest {
        val viewModel = viewModel(isHost = false)
        advanceUntilIdle()
        viewModel.onEvent(TeamCalendarScreenEvent.OpenCreateEventSheet(today))
        viewModel.onEvent(TeamCalendarScreenEvent.CreateEvent)
        viewModel.onEvent(TeamCalendarScreenEvent.DeleteEvent("event"))
        viewModel.onEvent(TeamCalendarScreenEvent.ConfirmDeleteEvent)
        advanceUntilIdle()
        assertFalse(viewModel.state.isCreateSheetOpen)
        assertNull(viewModel.state.pendingDeletionId)
        assertTrue(repository.created.isEmpty())
        assertTrue(repository.deleted.isEmpty())
    }

    @Test
    fun savingFreezesDraftBlocksDuplicateRequestsAndClosesOnlyOnSuccess() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        repository.createGate = CompletableDeferred()
        viewModel.onEvent(TeamCalendarScreenEvent.OpenCreateEventSheet(today))
        val chosenDate = today.plus(DatePeriod(days = 2))
        viewModel.onEvent(TeamCalendarScreenEvent.SetDraftDate(chosenDate))
        viewModel.onEvent(TeamCalendarScreenEvent.SetDraftHour(21))
        viewModel.onEvent(TeamCalendarScreenEvent.SetDraftMinute(35))
        viewModel.onEvent(TeamCalendarScreenEvent.SetDraftType(com.example.clubsrating.presentation.teamcalendar.CalendarEventType.TOURNAMENT))
        viewModel.onEvent(TeamCalendarScreenEvent.CreateEvent)
        viewModel.onEvent(TeamCalendarScreenEvent.CreateEvent)
        viewModel.onEvent(TeamCalendarScreenEvent.SetDraftDate(today))
        viewModel.onEvent(TeamCalendarScreenEvent.DismissCreateEventSheet)
        runCurrent()
        assertTrue(viewModel.state.isCreating)
        assertTrue(viewModel.state.isCreateSheetOpen)
        assertEquals(listOf(CreatedEvent(CalendarEventType.TOURNAMENT, chosenDate, 21, 35)), repository.created)
        assertEquals(chosenDate, viewModel.state.createDraft.date)
        repository.createGate?.complete(Result.success(Unit))
        advanceUntilIdle()
        assertFalse(viewModel.state.isCreating)
        assertFalse(viewModel.state.isCreateSheetOpen)
    }

    @Test
    fun failedCreationRetainsDraftAndAllowsRetry() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        repository.createResult = Result.failure(IllegalStateException("Offline"))
        viewModel.onEvent(TeamCalendarScreenEvent.OpenCreateEventSheet(today))
        viewModel.onEvent(TeamCalendarScreenEvent.SetDraftHour(22))
        viewModel.onEvent(TeamCalendarScreenEvent.CreateEvent)
        advanceUntilIdle()
        assertTrue(viewModel.state.isCreateSheetOpen)
        assertFalse(viewModel.state.isCreating)
        assertEquals(22, viewModel.state.createDraft.hour)
        assertEquals(AppError.UNKNOWN, viewModel.state.createFailure)
        repository.createResult = Result.success(Unit)
        viewModel.onEvent(TeamCalendarScreenEvent.CreateEvent)
        advanceUntilIdle()
        assertFalse(viewModel.state.isCreateSheetOpen)
        assertNull(viewModel.state.createErrorMessage)
        assertNull(viewModel.state.createFailure)
        assertEquals(2, repository.created.size)
    }

    @Test
    fun invalidDateIsRejectedWithoutWriting() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onEvent(TeamCalendarScreenEvent.OpenCreateEventSheet(today))
        viewModel.onEvent(TeamCalendarScreenEvent.SetDraftDate(maxCalendarDate(today).plus(DatePeriod(days = 1))))
        viewModel.onEvent(TeamCalendarScreenEvent.CreateEvent)
        advanceUntilIdle()
        assertTrue(repository.created.isEmpty())
        assertTrue(viewModel.state.isCreateSheetOpen)
        assertEquals("Invalid date", viewModel.state.createErrorMessage)
        assertEquals(maxCalendarDate(today).plus(DatePeriod(days = 1)), viewModel.state.createDraft.date)
    }

    @Test
    fun deletionRequiresConfirmationAndCanBeCancelled() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onEvent(TeamCalendarScreenEvent.DeleteEvent("event"))
        advanceUntilIdle()
        assertTrue(repository.deleted.isEmpty())
        viewModel.onEvent(TeamCalendarScreenEvent.DismissDeleteEvent)
        assertNull(viewModel.state.pendingDeletionId)
        viewModel.onEvent(TeamCalendarScreenEvent.DeleteEvent("event"))
        viewModel.onEvent(TeamCalendarScreenEvent.ConfirmDeleteEvent)
        viewModel.onEvent(TeamCalendarScreenEvent.ConfirmDeleteEvent)
        advanceUntilIdle()
        assertEquals(listOf("event"), repository.deleted)
        assertNull(viewModel.state.pendingDeletionId)
    }

    @Test
    fun observationSortsEventsAndReportsRecoverableLoadingErrors() = runTest {
        val early = domainEvent("early", hour = 18)
        repository.events.value = Result.success(listOf(domainEvent(), early))
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(listOf("early", "event"), viewModel.state.allEvents.map { it.id })
        repository.events.value = Result.failure(IllegalStateException("Offline"))
        advanceUntilIdle()
        assertFalse(viewModel.state.isLoading)
        assertEquals(AppError.UNKNOWN, viewModel.state.loadError)
        assertEquals(2, viewModel.state.allEvents.size)
        repository.events.value = Result.success(emptyList())
        viewModel.onEvent(TeamCalendarScreenEvent.Refresh)
        advanceUntilIdle()
        assertNull(viewModel.state.loadError)
        assertTrue(viewModel.state.allEvents.isEmpty())
    }

    @Test
    fun liveUpdatesRetainUnchangedEventInstancesAndIgnoreMetadataOnlyChanges() = runTest {
        val first = domainEvent("first")
        val second = domainEvent("second", hour = 21)
        repository.events.value = Result.success(listOf(first, second))
        val viewModel = viewModel()
        advanceUntilIdle()
        val initialEvents = viewModel.state.allEvents

        repository.events.value = Result.success(listOf(first.copy(createdAtMs = 1), second))
        advanceUntilIdle()
        assertSame(initialEvents, viewModel.state.allEvents)

        repository.events.value = Result.success(listOf(first.copy(likes = listOf("Sam")), second.copy(createdAtMs = 2)))
        advanceUntilIdle()
        assertSame(initialEvents[1], viewModel.state.allEvents[1])
        assertEquals(listOf("Sam"), viewModel.state.allEvents[0].likes.map { it.userId })
    }

    @Test
    fun failedReactionRestoresActualResponseInsteadOfLeavingFalseConfirmation() = runTest {
        repository.events.value = Result.success(listOf(domainEvent()))
        repository.reactionGate = CompletableDeferred()
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onEvent(TeamCalendarScreenEvent.ToggleLike("event"))
        viewModel.onEvent(TeamCalendarScreenEvent.ToggleDislike("event"))
        runCurrent()
        assertEquals(CalendarResponse.ACCEPTED, viewModel.state.allEvents.single().responseFor("Alex"))
        assertEquals(setOf("event"), viewModel.state.pendingReactionIds)
        assertEquals(1, repository.reactions.size)
        repository.reactionGate?.complete(Result.failure(IllegalStateException("Offline")))
        advanceUntilIdle()
        assertEquals(CalendarResponse.PENDING, viewModel.state.allEvents.single().responseFor("Alex"))
        assertTrue(viewModel.state.pendingReactionIds.isEmpty())
        assertEquals(AppError.UNKNOWN, viewModel.state.actionFailure?.error)
    }

    @Test
    fun responsesCanBeChangedOrWithdrawnWithoutKeepingBothReactions() = runTest {
        repository.events.value = Result.success(listOf(domainEvent()))
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onEvent(TeamCalendarScreenEvent.ToggleLike("event"))
        advanceUntilIdle()
        assertEquals(CalendarResponse.ACCEPTED, viewModel.state.allEvents.single().responseFor("Alex"))
        viewModel.onEvent(TeamCalendarScreenEvent.ToggleDislike("event"))
        advanceUntilIdle()
        assertEquals(CalendarResponse.DECLINED, viewModel.state.allEvents.single().responseFor("Alex"))
        assertTrue(viewModel.state.allEvents.single().likes.isEmpty())
        viewModel.onEvent(TeamCalendarScreenEvent.ToggleDislike("event"))
        advanceUntilIdle()
        assertEquals(CalendarResponse.PENDING, viewModel.state.allEvents.single().responseFor("Alex"))
    }

    @Test
    fun exportRequestIsPreparedByTheViewModelAndClearedAfterPlatformHandling() = runTest {
        repository.events.value = Result.success(listOf(domainEvent().copy(likes = listOf("Alex"))))
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onEvent(TeamCalendarScreenEvent.RequestCalendarExport("event", "Training"))

        assertEquals("Training", viewModel.state.calendarExportRequest?.title)
        assertEquals(null, viewModel.state.calendarExportError)
        viewModel.onEvent(TeamCalendarScreenEvent.CalendarExportCompleted)
        assertEquals(null, viewModel.state.calendarExportRequest)
    }

    @Test
    fun unavailableExportBecomesUiErrorState() = runTest {
        repository.events.value = Result.success(listOf(domainEvent()))
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onEvent(TeamCalendarScreenEvent.RequestCalendarExport("event", "Training"))

        assertNull(viewModel.state.calendarExportRequest)
        assertEquals(CalendarExportFailure.UNAVAILABLE, viewModel.state.calendarExportError)
        viewModel.onEvent(TeamCalendarScreenEvent.DismissCalendarExportError)
        assertNull(viewModel.state.calendarExportError)
    }

    @Test
    fun firstLoadFailureStopsLoadingWithoutHidingHostPermissions() = runTest {
        repository.events.value = Result.failure(IllegalStateException("Offline"))
        val viewModel = viewModel()
        advanceUntilIdle()
        assertFalse(viewModel.state.isLoading)
        assertEquals(AppError.UNKNOWN, viewModel.state.loadError)
        assertTrue(viewModel.state.isCurrentUserHost)
    }

    @Test
    fun failedDeletionClearsBusyStateAndReportsTheFailure() = runTest {
        repository.deleteResult = Result.failure(IllegalStateException("Offline"))
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.onEvent(TeamCalendarScreenEvent.DeleteEvent("event"))
        viewModel.onEvent(TeamCalendarScreenEvent.ConfirmDeleteEvent)
        advanceUntilIdle()
        assertFalse(viewModel.state.isDeleting)
        assertNull(viewModel.state.pendingDeletionId)
        assertEquals(AppError.UNKNOWN, viewModel.state.actionFailure?.error)
    }

    @Test
    fun notificationOpensTheRequestedEventAfterItLoads() = runTest {
        val viewModel = viewModel()
        runCurrent()
        viewModel.onEvent(TeamCalendarScreenEvent.OpenNotificationEvent("target"))
        assertEquals("target", viewModel.state.pendingNotificationEventId)
        repository.events.value = Result.success(listOf(domainEvent("other"), domainEvent("target")))
        runCurrent()
        assertEquals("target", viewModel.state.detailsEventId)
        assertNull(viewModel.state.pendingNotificationEventId)
        viewModel.onEvent(TeamCalendarScreenEvent.DismissDetails)
        assertNull(viewModel.state.detailsEventId)
    }

    @Test
    fun missingNotificationEventIsReportedWithoutOpeningAnotherEvent() = runTest {
        repository.events.value = Result.success(listOf(domainEvent("other")))
        val viewModel = viewModel()
        runCurrent()
        viewModel.onEvent(TeamCalendarScreenEvent.OpenNotificationEvent("deleted"))
        advanceUntilIdle()
        assertNull(viewModel.state.detailsEventId)
        assertTrue(viewModel.state.notificationEventUnavailable)
        viewModel.onEvent(TeamCalendarScreenEvent.ConsumeNotificationEventUnavailable)
        assertFalse(viewModel.state.notificationEventUnavailable)
        repository.events.value = Result.success(listOf(domainEvent("deleted")))
        runCurrent()
        assertEquals("deleted", viewModel.state.detailsEventId)
    }

    @Test
    fun manuallyOpeningAnotherEventCancelsThePendingNotification() = runTest {
        repository.events.value = Result.success(listOf(domainEvent("other")))
        val viewModel = viewModel()
        runCurrent()
        viewModel.onEvent(TeamCalendarScreenEvent.OpenNotificationEvent("target"))
        viewModel.onEvent(TeamCalendarScreenEvent.OpenDetails("other"))
        assertNull(viewModel.state.pendingNotificationEventId)
        repository.events.value = Result.success(listOf(domainEvent("other"), domainEvent("target")))
        advanceUntilIdle()
        assertEquals("other", viewModel.state.detailsEventId)
        assertFalse(viewModel.state.notificationEventUnavailable)
    }

    private fun viewModel(isHost: Boolean = true): TeamCalendarScreenViewModel {
        val session = object : LoginRepository {
            override suspend fun restoreSession(): Result<LoginSession?> = Result.success(LoginSession("Alex", isHost, "club"))
        }
        return TeamCalendarScreenViewModel(
            RestoreSessionUseCase(session),
            ObserveTeamCalendarEventsUseCase(repository),
            CreateTeamCalendarEventUseCase(repository),
            DeleteTeamCalendarEventUseCase(repository),
            ToggleTeamCalendarReactionUseCase(repository),
            calendarDateProvider = CalendarDateProvider { today },
            localHourProvider = { 9 },
            invalidDateMessageProvider = { "Invalid date" },
        ).also { viewModels.put("calendar", it) }
    }

    private fun domainEvent(
        id: String = "event",
        hour: Int = 20,
    ) = TeamCalendarEvent(
        id = id,
        type = CalendarEventType.TRAINING,
        date = today,
        hour = hour,
        minute = 0,
        createdByUserId = "Host",
        createdAtMs = 0,
        likes = emptyList(),
        dislikes = emptyList(),
    )

    private data class CreatedEvent(val type: CalendarEventType, val date: LocalDate, val hour: Int, val minute: Int)

    private class FakeCalendarRepository : TeamCalendarRepository {
        val events = MutableStateFlow<Result<List<TeamCalendarEvent>>>(Result.success(emptyList()))
        val created = mutableListOf<CreatedEvent>()
        val deleted = mutableListOf<String>()
        val reactions = mutableListOf<Pair<String, TeamReactionType>>()
        var createResult: Result<Unit> = Result.success(Unit)
        var deleteResult: Result<Unit> = Result.success(Unit)
        var createGate: CompletableDeferred<Result<Unit>>? = null
        var reactionGate: CompletableDeferred<Result<Unit>>? = null

        override fun observeEvents() = events

        override suspend fun createEvent(
            type: CalendarEventType,
            date: LocalDate,
            hour: Int,
            minute: Int,
        ): Result<Unit> {
            created += CreatedEvent(type, date, hour, minute)
            return createGate?.await() ?: createResult
        }

        override suspend fun deleteEvent(eventId: String): Result<Unit> {
            deleted += eventId
            return deleteResult
        }

        override suspend fun toggleReaction(
            eventId: String,
            reaction: TeamReactionType,
        ): Result<Unit> {
            reactions += eventId to reaction
            return reactionGate?.await() ?: Result.success(Unit)
        }
    }
}
