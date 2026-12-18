package com.example.clubsrating.presentation.teamcalendar

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.button_cancel
import clubsrating.composeapp.generated.resources.calendar_declined_title
import clubsrating.composeapp.generated.resources.calendar_delete_action
import clubsrating.composeapp.generated.resources.calendar_delete_message
import clubsrating.composeapp.generated.resources.calendar_delete_title
import clubsrating.composeapp.generated.resources.calendar_deleting
import clubsrating.composeapp.generated.resources.calendar_empty_description
import clubsrating.composeapp.generated.resources.calendar_empty_title
import clubsrating.composeapp.generated.resources.calendar_export_error
import clubsrating.composeapp.generated.resources.calendar_export_invalid_time
import clubsrating.composeapp.generated.resources.calendar_export_unavailable
import clubsrating.composeapp.generated.resources.calendar_notification_event_unavailable
import clubsrating.composeapp.generated.resources.calendar_pending_title
import clubsrating.composeapp.generated.resources.calendar_select_event_description
import clubsrating.composeapp.generated.resources.calendar_select_event_title
import clubsrating.composeapp.generated.resources.calendar_upcoming_title
import clubsrating.composeapp.generated.resources.common_retry
import clubsrating.composeapp.generated.resources.event_add
import clubsrating.composeapp.generated.resources.not_loaded_calendar
import clubsrating.composeapp.generated.resources.not_loaded_desc
import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.AnalyticsParamKey
import com.example.clubsrating.analytics.AnalyticsParamValue
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.TeamCalendarAnalyticsEvent
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.application.LocalFloatingBottomBarInset
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.BottomSheet
import com.example.clubsrating.components.TwoPaneMinWidth
import com.example.clubsrating.components.buttons.AppFloatingActionButton
import com.example.clubsrating.components.error.LocalAppErrorSheet
import com.example.clubsrating.components.error.ReportActionError
import com.example.clubsrating.components.error.ReportScreenError
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.components.error.description
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.presentation.teamcalendar.components.CalendarEventSkeleton
import com.example.clubsrating.presentation.teamcalendar.components.TeamCalendarEventCard
import com.example.clubsrating.presentation.teamcalendar.components.TeamCalendarEventItem
import com.example.clubsrating.presentation.teamcalendar.components.TeamCalendarParticipantsDialog
import com.example.clubsrating.presentation.teamcalendar.components.TeamCreateEventBottomSheet
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

@Composable
fun TeamCalendarScreen(viewModel: TeamCalendarScreenViewModel) {
    TrackScreenView(AnalyticsScreen.TEAM_CALENDAR)
    val state = viewModel.state
    val errorSheet = LocalAppErrorSheet.current
    val exporter = rememberCalendarExporter()
    val today = viewModel.today

    ReportScreenError(
        key = "calendar",
        error = state.loadError?.let { ScreenError(it, hasData = state.allEvents.isNotEmpty()) },
        isLoading = state.isLoading,
        // Not on top of a sheet or dialog this screen is showing itself.
        isSuppressed = state.isCreateSheetOpen ||
            state.detailsEventId != null ||
            state.participantsEventId != null ||
            state.pendingDeletionId != null,
        onRetry = { viewModel.onEvent(TeamCalendarScreenEvent.Refresh) },
    )
    ReportActionError(
        key = "calendar_action",
        error = state.actionFailure?.let { ScreenError(it.error, isAction = true) },
        occurrence = state.actionFailure?.id,
        onDismiss = { viewModel.onEvent(TeamCalendarScreenEvent.ConsumeError) },
    )
    ReportActionError(
        key = "calendar_notification",
        error = ScreenError(AppError.NOT_FOUND, description = Res.string.calendar_notification_event_unavailable)
            .takeIf { state.notificationEventUnavailable },
        onDismiss = { viewModel.onEvent(TeamCalendarScreenEvent.ConsumeNotificationEventUnavailable) },
    )
    ReportActionError(
        key = "calendar_export",
        error = state.calendarExportError?.let { failure ->
            ScreenError(
                AppError.UNKNOWN,
                description = when (failure) {
                    CalendarExportFailure.UNAVAILABLE -> Res.string.calendar_export_unavailable
                    CalendarExportFailure.INVALID_TIME -> Res.string.calendar_export_invalid_time
                    CalendarExportFailure.PLATFORM_ERROR -> Res.string.calendar_export_error
                },
            )
        },
        onDismiss = { viewModel.onEvent(TeamCalendarScreenEvent.DismissCalendarExportError) },
    )

    LaunchedEffect(state.calendarExportRequest) {
        val request = state.calendarExportRequest ?: return@LaunchedEffect
        if (exporter == null) {
            viewModel.onEvent(TeamCalendarScreenEvent.CalendarExportFailed(CalendarExportFailure.UNAVAILABLE))
        } else {
            try {
                exporter(request)
                viewModel.onEvent(TeamCalendarScreenEvent.CalendarExportCompleted)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                viewModel.onEvent(TeamCalendarScreenEvent.CalendarExportFailed(CalendarExportFailure.PLATFORM_ERROR))
            }
        }
    }

    TeamCalendarScreenContent(
        state = state,
        today = today,
        isExportAvailable = exporter != null,
        onExport = { id, title ->
            viewModel.onEvent(TeamCalendarScreenEvent.RequestCalendarExport(id, title))
        },
        onDetailsOpened = { AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.EVENT_DETAILS_OPENED) },
        onMonthNavigated = { forward ->
            AnalyticsManager.logEvent(
                TeamCalendarAnalyticsEvent.MONTH_NAVIGATED,
                mapOf(AnalyticsParamKey.DIRECTION to if (forward) AnalyticsParamValue.NEXT else AnalyticsParamValue.PREVIOUS),
            )
        },
        onEvent = { event ->
            if (event is TeamCalendarScreenEvent.Refresh) errorSheet.onUserRetry("calendar")
            viewModel.onEvent(event)
        },
    )
}

@Composable
internal fun TeamCalendarScreenContent(
    state: TeamCalendarScreenViewState,
    today: LocalDate,
    onEvent: (TeamCalendarScreenEvent) -> Unit,
    onMonthNavigated: (Boolean) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    onDetailsOpened: () -> Unit = {},
    isExportAvailable: Boolean = false,
    onExport: (String, String) -> Unit = { _, _ -> },
) {
    val bottomInset = LocalFloatingBottomBarInset.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // On a tablet the selected event is shown next to the list instead of in a sheet over it.
        val isTwoPane = maxWidth >= TwoPaneMinWidth
        val respond = remember(listState, onEvent, isTwoPane) {
            { event: TeamCalendarScreenEvent ->
                listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
                if (!isTwoPane) onEvent(TeamCalendarScreenEvent.DismissDetails)
                onEvent(event)
            }
        }
        val detailsEvent = state.detailsEventId?.let { id -> state.allEvents.firstOrNull { it.id == id } }
        val details: @Composable (CalendarEventUiModel) -> Unit = { event ->
            TeamCalendarEventCard(
                event = event,
                currentUserId = state.currentUserId,
                isResponding = event.id in state.pendingReactionIds,
                today = today,
                onAgree = { respond(TeamCalendarScreenEvent.ToggleLike(event.id)) },
                onDecline = { respond(TeamCalendarScreenEvent.ToggleDislike(event.id)) },
                onShowParticipants = {
                    if (!isTwoPane) onEvent(TeamCalendarScreenEvent.DismissDetails)
                    onEvent(TeamCalendarScreenEvent.ShowParticipants(event.id))
                },
                onExport = if (isExportAvailable && event.responseFor(state.currentUserId) == CalendarResponse.ACCEPTED) {
                    { title -> onExport(event.id, title) }
                } else {
                    null
                },
                onDelete = if (state.isCurrentUserHost) {
                    {
                        onEvent(TeamCalendarScreenEvent.DismissDetails)
                        onEvent(TeamCalendarScreenEvent.DeleteEvent(event.id))
                    }
                } else {
                    null
                },
            )
        }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0f),
            floatingActionButton = {
                if (state.isCurrentUserHost) {
                    AppFloatingActionButton(
                        modifier = Modifier.padding(bottom = (bottomInset - DimensionsImplementation.spacing.spacingM).coerceAtLeast(0.dp)),
                        onClick = { onEvent(TeamCalendarScreenEvent.OpenCreateEventSheet(today)) },
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = stringResource(Res.string.event_add))
                    }
                }
            },
        ) { padding ->
            val list: @Composable () -> Unit = {
                TeamCalendarEventList(
                    events = state.allEvents,
                    currentUserId = state.currentUserId,
                    isHost = state.isCurrentUserHost,
                    today = today,
                    isLoading = state.isLoading,
                    loadError = state.loadError,
                    pendingReactionIds = state.pendingReactionIds,
                    listState = listState,
                    bottomPadding = maxOf(bottomInset, padding.calculateBottomPadding()) + DimensionsImplementation.spacing.spacing4XL,
                    onEvent = onEvent,
                    onRespond = respond,
                    onOpenDetails = {
                        onDetailsOpened()
                        onEvent(TeamCalendarScreenEvent.OpenDetails(it))
                    },
                )
            }
            if (isTwoPane && state.allEvents.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingM)) {
                    Box(Modifier.weight(1f)) { list() }
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState())
                            .padding(top = DimensionsImplementation.spacing.spacingS),
                    ) {
                        if (detailsEvent != null) {
                            details(detailsEvent)
                        } else {
                            AppStateHeader(
                                title = stringResource(Res.string.calendar_select_event_title),
                                description = stringResource(Res.string.calendar_select_event_description),
                                icon = Icons.Outlined.CalendarMonth,
                            )
                        }
                    }
                }
            } else {
                list()
            }
        }
        if (!isTwoPane && detailsEvent != null) {
            BottomSheet(onDismissRequest = { onEvent(TeamCalendarScreenEvent.DismissDetails) }) {
                details(detailsEvent)
            }
        }
    }
    if (state.isCreateSheetOpen && state.isCurrentUserHost) {
        TeamCreateEventBottomSheet(
            draft = state.createDraft,
            today = today,
            isCreating = state.isCreating,
            errorMessage = state.createErrorMessage ?: state.createFailure?.let { stringResource(it.description) },
            onDateChange = { onEvent(TeamCalendarScreenEvent.SetDraftDate(it)) },
            onTypeChange = { onEvent(TeamCalendarScreenEvent.SetDraftType(it)) },
            onHourChange = { onEvent(TeamCalendarScreenEvent.SetDraftHour(it)) },
            onMinuteChange = { onEvent(TeamCalendarScreenEvent.SetDraftMinute(it)) },
            onDismiss = { onEvent(TeamCalendarScreenEvent.DismissCreateEventSheet) },
            onCreate = { onEvent(TeamCalendarScreenEvent.CreateEvent) },
            onMonthNavigated = onMonthNavigated,
        )
    }
    TeamCalendarDialogs(state, onEvent, today)
}

@Composable
private fun TeamCalendarEventList(
    events: List<CalendarEventUiModel>,
    currentUserId: String?,
    isHost: Boolean,
    today: LocalDate,
    isLoading: Boolean,
    loadError: AppError?,
    pendingReactionIds: Set<String>,
    listState: LazyListState,
    bottomPadding: Dp,
    onEvent: (TeamCalendarScreenEvent) -> Unit,
    onRespond: (TeamCalendarScreenEvent) -> Unit,
    onOpenDetails: (String) -> Unit,
) {
    val spacing = DimensionsImplementation.spacing
    val eventGroups = remember(events, currentUserId) {
        groupCalendarEvents(events, currentUserId)
    }
    val eventSections = remember(eventGroups) {
        listOf(
            Triple("open-votes", Res.string.calendar_pending_title, eventGroups.pending),
            Triple("upcoming", Res.string.calendar_upcoming_title, eventGroups.accepted),
            Triple("declined", Res.string.calendar_declined_title, eventGroups.declined),
        )
    }
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = spacing.spacingS,
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.spacingS),
    ) {
        if (isLoading) {
            item(key = "loading") {
                CalendarEventSkeleton()
            }
        }
        if (loadError != null) {
            item(key = "error") {
                AppCard {
                    Column(modifier = Modifier.padding(spacing.spacingS)) {
                        AppStateHeader(
                            title = stringResource(Res.string.not_loaded_calendar),
                            description = stringResource(Res.string.not_loaded_desc),
                            icon = Icons.Outlined.Refresh,
                            compact = true,
                        )
                        TextButton(
                            onClick = { onEvent(TeamCalendarScreenEvent.Refresh) },
                            modifier = Modifier.align(Alignment.CenterHorizontally).focusRing(CircleShape),
                        ) {
                            Text(stringResource(Res.string.common_retry))
                        }
                    }
                }
            }
        } else if (!isLoading && events.isEmpty()) {
            item(key = "empty") {
                AppStateHeader(
                    title = stringResource(Res.string.calendar_empty_title),
                    description = stringResource(Res.string.calendar_empty_description),
                    icon = Icons.Outlined.CalendarMonth,
                )
            }
        }
        eventSections.forEach { (key, title, sectionEvents) ->
            if (sectionEvents.isNotEmpty()) {
                item(key = "$key-header") {
                    Text(
                        text = stringResource(title),
                        modifier = Modifier.animateItem().padding(top = spacing.spacingXS, bottom = DimensionsImplementation.spacing.spacing3XS),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(sectionEvents, key = { "event-${it.id}" }) { event ->
                TeamCalendarEventItem(
                    event = event,
                    currentUserId = currentUserId,
                    modifier = Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null, placementSpec = tween(400)),
                    isResponding = event.id in pendingReactionIds,
                    today = today,
                    onAgree = { onRespond(TeamCalendarScreenEvent.ToggleLike(event.id)) },
                    onDecline = { onRespond(TeamCalendarScreenEvent.ToggleDislike(event.id)) },
                    onShowParticipants = { onEvent(TeamCalendarScreenEvent.ShowParticipants(event.id)) },
                    onOpenDetails = { onOpenDetails(event.id) },
                    onDelete = if (isHost) {
                        { onEvent(TeamCalendarScreenEvent.DeleteEvent(event.id)) }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

@Composable
private fun TeamCalendarDialogs(
    state: TeamCalendarScreenViewState,
    onEvent: (TeamCalendarScreenEvent) -> Unit,
    today: LocalDate,
) {
    if (state.pendingDeletionId != null) {
        AlertDialog(
            onDismissRequest = { onEvent(TeamCalendarScreenEvent.DismissDeleteEvent) },
            title = { Text(stringResource(Res.string.calendar_delete_title), modifier = Modifier.semantics { heading() }) },
            text = { Text(stringResource(Res.string.calendar_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    onEvent(TeamCalendarScreenEvent.ConfirmDeleteEvent)
                }, enabled = !state.isDeleting, modifier = Modifier.focusRing(CircleShape)) {
                    Text(
                        stringResource(if (state.isDeleting) Res.string.calendar_deleting else Res.string.calendar_delete_action),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    onEvent(TeamCalendarScreenEvent.DismissDeleteEvent)
                }, enabled = !state.isDeleting, modifier = Modifier.focusRing(CircleShape)) {
                    Text(stringResource(Res.string.button_cancel))
                }
            },
        )
    }
    val participantsEvent = state.participantsEventId?.let { id -> state.allEvents.firstOrNull { it.id == id } }
    if (participantsEvent != null) {
        TeamCalendarParticipantsDialog(
            event = participantsEvent,
            onDismiss = { onEvent(TeamCalendarScreenEvent.DismissParticipantsDialog) },
            today = today,
        )
    }
}

private fun previewCalendarState() = TeamCalendarScreenViewState(
    currentUserId = "Alex",
    allEvents = listOf(
        TeamCalendarPreviewData.event,
        TeamCalendarPreviewData.event.copy(
            id = "training",
            type = CalendarEventType.TRAINING,
            date = LocalDate(2026, 10, 29),
            likes = emptyList(),
            dislikes = emptyList(),
        ),
    ),
    isCurrentUserHost = true,
    isHostStatusResolved = true,
    isLoading = false,
)

@ScreenPreviews
@Composable
private fun TeamCalendarScreenPreview() {
    AppPreview { TeamCalendarScreenContent(previewCalendarState(), LocalDate(2026, 10, 28), {}) }
}

@ScreenPreviews
@Composable
private fun TeamCalendarPlayerScreenPreview() {
    AppPreview {
        TeamCalendarScreenContent(
            previewCalendarState().copy(isCurrentUserHost = false, currentUserId = "Jordan"),
            LocalDate(2026, 10, 28),
            {},
        )
    }
}

@ScreenPreviews
@Composable
private fun TeamCalendarEmptyScreenPreview() {
    AppPreview {
        TeamCalendarScreenContent(previewCalendarState().copy(allEvents = emptyList()), LocalDate(2026, 10, 28), {})
    }
}

@ScreenPreviews
@Composable
private fun TeamCalendarLoadingScreenPreview() {
    AppPreview { TeamCalendarScreenContent(TeamCalendarScreenViewState(), LocalDate(2026, 10, 28), {}) }
}

@ScreenPreviews
@Composable
private fun TeamCalendarErrorScreenPreview() {
    AppPreview {
        TeamCalendarScreenContent(
            previewCalendarState().copy(allEvents = emptyList(), loadError = AppError.NO_INTERNET),
            LocalDate(2026, 10, 28),
            {},
        )
    }
}
