package com.example.ofcapp.presentation.teamcalendar

import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AnalyticsParamKey
import com.example.ofcapp.analytics.AnalyticsParamValue
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.TeamCalendarAnalyticsEvent
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.components.AppCard
import com.example.ofcapp.components.AppStateHeader
import com.example.ofcapp.components.BottomSheet
import com.example.ofcapp.components.buttons.AppFloatingActionButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.presentation.teamcalendar.components.TeamCalendarEventCard
import com.example.ofcapp.presentation.teamcalendar.components.TeamCalendarEventItem
import com.example.ofcapp.presentation.teamcalendar.components.TeamCalendarParticipantsDialog
import com.example.ofcapp.presentation.teamcalendar.components.TeamCreateEventBottomSheet
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ScreenPreviews
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.LocalDate
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.button_cancel
import ofcapp.composeapp.generated.resources.calendar_declined_title
import ofcapp.composeapp.generated.resources.calendar_delete_action
import ofcapp.composeapp.generated.resources.calendar_delete_message
import ofcapp.composeapp.generated.resources.calendar_delete_title
import ofcapp.composeapp.generated.resources.calendar_deleting
import ofcapp.composeapp.generated.resources.calendar_empty_description
import ofcapp.composeapp.generated.resources.calendar_empty_title
import ofcapp.composeapp.generated.resources.calendar_export_close
import ofcapp.composeapp.generated.resources.calendar_export_error
import ofcapp.composeapp.generated.resources.calendar_export_error_title
import ofcapp.composeapp.generated.resources.calendar_export_invalid_time
import ofcapp.composeapp.generated.resources.calendar_export_unavailable
import ofcapp.composeapp.generated.resources.calendar_load_error
import ofcapp.composeapp.generated.resources.calendar_pending_title
import ofcapp.composeapp.generated.resources.calendar_upcoming_title
import ofcapp.composeapp.generated.resources.common_retry
import ofcapp.composeapp.generated.resources.event_add
import org.jetbrains.compose.resources.stringResource

@Composable
fun TeamCalendarScreen(viewModel: TeamCalendarScreenViewModel) {
    TrackScreenView(AnalyticsScreen.TEAM_CALENDAR)
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }
    val exporter = rememberCalendarExporter()
    val exportError = stringResource(Res.string.calendar_export_error)
    val invalidTime = stringResource(Res.string.calendar_export_invalid_time)
    val unavailable = stringResource(Res.string.calendar_export_unavailable)
    val today = viewModel.today

    LaunchedEffect(state.calendarExportRequest) {
        val request = state.calendarExportRequest ?: return@LaunchedEffect
        if (exporter == null) {
            AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.EXPORT_FAILED)
            viewModel.onEvent(TeamCalendarScreenEvent.CalendarExportFailed(CalendarExportFailure.UNAVAILABLE))
        } else {
            try {
                exporter(request)
                AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.EXPORT_SUCCEEDED)
                viewModel.onEvent(TeamCalendarScreenEvent.CalendarExportCompleted)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.EXPORT_FAILED)
                viewModel.onEvent(TeamCalendarScreenEvent.CalendarExportFailed(CalendarExportFailure.PLATFORM_ERROR))
            }
        }
    }

    LaunchedEffect(state.errorMessage) {
        val message = state.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.onEvent(TeamCalendarScreenEvent.ConsumeError)
    }

    TeamCalendarScreenContent(
        state = state,
        today = today,
        snackbarHostState = snackbarHostState,
        isExportAvailable = exporter != null,
        onExport = { id, title ->
            AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.EXPORT_CLICKED)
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
            when (event) {
                is TeamCalendarScreenEvent.OpenCreateEventSheet ->
                    AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.CREATE_DIALOG_OPENED)
                is TeamCalendarScreenEvent.SetDraftDate ->
                    AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.DATE_SELECTED)
                is TeamCalendarScreenEvent.ToggleLike ->
                    AnalyticsManager.logEvent(
                        TeamCalendarAnalyticsEvent.REACTION_TOGGLED,
                        mapOf(AnalyticsParamKey.REACTION to AnalyticsParamValue.LIKE),
                    )
                is TeamCalendarScreenEvent.ToggleDislike ->
                    AnalyticsManager.logEvent(
                        TeamCalendarAnalyticsEvent.REACTION_TOGGLED,
                        mapOf(AnalyticsParamKey.REACTION to AnalyticsParamValue.DISLIKE),
                    )
                TeamCalendarScreenEvent.ConfirmDeleteEvent ->
                    AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.EVENT_DELETED)
                is TeamCalendarScreenEvent.ShowParticipants ->
                    AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.PARTICIPANTS_DIALOG_OPENED)
                TeamCalendarScreenEvent.CreateEvent ->
                    AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.EVENT_CREATE_CONFIRMED)
                else -> Unit
            }
            viewModel.onEvent(event)
        },
    )
    state.calendarExportError?.let { error ->
        val message = when (error) {
            CalendarExportFailure.UNAVAILABLE -> unavailable
            CalendarExportFailure.INVALID_TIME -> invalidTime
            CalendarExportFailure.PLATFORM_ERROR -> exportError
        }
        AlertDialog(
            onDismissRequest = { viewModel.onEvent(TeamCalendarScreenEvent.DismissCalendarExportError) },
            title = { Text(stringResource(Res.string.calendar_export_error_title)) },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { viewModel.onEvent(TeamCalendarScreenEvent.DismissCalendarExportError) }) {
                    Text(stringResource(Res.string.calendar_export_close))
                }
            },
        )
    }
}

@Composable
internal fun TeamCalendarScreenContent(
    state: TeamCalendarScreenViewState,
    today: LocalDate,
    onEvent: (TeamCalendarScreenEvent) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onMonthNavigated: (Boolean) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    onDetailsOpened: () -> Unit = {},
    isExportAvailable: Boolean = false,
    onExport: (String, String) -> Unit = { _, _ -> },
) {
    val bottomInset = LocalFloatingBottomBarInset.current
    val detailsEventId = remember { mutableStateOf<String?>(null) }
    val respond = remember(listState, onEvent) {
        { event: TeamCalendarScreenEvent ->
            listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
            detailsEventId.value = null
            onEvent(event)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0f),
        snackbarHost = { SnackbarHost(snackbarHostState, modifier = Modifier.padding(bottom = bottomInset)) },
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
        TeamCalendarEventList(
            events = state.allEvents,
            currentUserId = state.currentUserId,
            isHost = state.isCurrentUserHost,
            today = today,
            isLoading = state.isLoading,
            loadErrorMessage = state.loadErrorMessage,
            pendingReactionIds = state.pendingReactionIds,
            listState = listState,
            bottomPadding = maxOf(bottomInset, padding.calculateBottomPadding()) + DimensionsImplementation.spacing.spacing4XL,
            onEvent = onEvent,
            onRespond = respond,
            onOpenDetails = {
                onDetailsOpened()
                detailsEventId.value = it
            },
        )
    }
    val detailsEvent = detailsEventId.value?.let { id -> state.allEvents.firstOrNull { it.id == id } }
    if (detailsEvent != null) {
        BottomSheet(onDismissRequest = { detailsEventId.value = null }) {
            TeamCalendarEventCard(
                event = detailsEvent,
                currentUserId = state.currentUserId,
                isResponding = detailsEvent.id in state.pendingReactionIds,
                today = today,
                onAgree = { respond(TeamCalendarScreenEvent.ToggleLike(detailsEvent.id)) },
                onDecline = { respond(TeamCalendarScreenEvent.ToggleDislike(detailsEvent.id)) },
                onShowParticipants = {
                    detailsEventId.value = null
                    onEvent(TeamCalendarScreenEvent.ShowParticipants(detailsEvent.id))
                },
                onExport = if (isExportAvailable && detailsEvent.responseFor(state.currentUserId) == CalendarResponse.ACCEPTED) {
                    { title -> onExport(detailsEvent.id, title) }
                } else {
                    null
                },
                onDelete = if (state.isCurrentUserHost) {
                    {
                        detailsEventId.value = null
                        onEvent(TeamCalendarScreenEvent.DeleteEvent(detailsEvent.id))
                    }
                } else {
                    null
                },
            )
        }
    }
    if (state.isCreateSheetOpen && state.isCurrentUserHost) {
        TeamCreateEventBottomSheet(
            draft = state.createDraft,
            today = today,
            isCreating = state.isCreating,
            errorMessage = state.createErrorMessage,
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
    loadErrorMessage: String?,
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
                Row(
                    modifier = Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingL),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                }
            }
        }
        if (loadErrorMessage != null) {
            item(key = "error") {
                AppCard {
                    Column(modifier = Modifier.padding(spacing.spacingS)) {
                        AppStateHeader(
                            title = stringResource(Res.string.calendar_load_error),
                            description = loadErrorMessage,
                            icon = Icons.Outlined.CloudOff,
                            compact = true,
                        )
                        TextButton(
                            onClick = { onEvent(TeamCalendarScreenEvent.Refresh) },
                            modifier = Modifier.align(Alignment.CenterHorizontally),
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
            title = { Text(stringResource(Res.string.calendar_delete_title)) },
            text = { Text(stringResource(Res.string.calendar_delete_message)) },
            confirmButton = {
                TextButton(onClick = { onEvent(TeamCalendarScreenEvent.ConfirmDeleteEvent) }, enabled = !state.isDeleting) {
                    Text(
                        stringResource(if (state.isDeleting) Res.string.calendar_deleting else Res.string.calendar_delete_action),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { onEvent(TeamCalendarScreenEvent.DismissDeleteEvent) }, enabled = !state.isDeleting) {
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
            previewCalendarState().copy(allEvents = emptyList(), loadErrorMessage = "Offline"),
            LocalDate(2026, 10, 28),
            {},
        )
    }
}
