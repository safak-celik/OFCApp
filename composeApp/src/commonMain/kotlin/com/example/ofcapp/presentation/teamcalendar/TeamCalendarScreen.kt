package com.example.ofcapp.presentation.teamcalendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AnalyticsParamKey
import com.example.ofcapp.analytics.AnalyticsParamValue
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.TeamCalendarAnalyticsEvent
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.components.AppCard
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.presentation.teamcalendar.components.ScrollableTimePicker
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import com.example.ofcapp.utils.preview.ScreenPreviews
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.agree
import ofcapp.composeapp.generated.resources.button_cancel
import ofcapp.composeapp.generated.resources.button_close
import ofcapp.composeapp.generated.resources.button_create
import ofcapp.composeapp.generated.resources.choose_time_label
import ofcapp.composeapp.generated.resources.create_team_event
import ofcapp.composeapp.generated.resources.delete_entry
import ofcapp.composeapp.generated.resources.disagree
import ofcapp.composeapp.generated.resources.event_add
import ofcapp.composeapp.generated.resources.event_type_friendly_match
import ofcapp.composeapp.generated.resources.event_type_label
import ofcapp.composeapp.generated.resources.event_type_league_match
import ofcapp.composeapp.generated.resources.event_type_play_offs
import ofcapp.composeapp.generated.resources.event_type_stream
import ofcapp.composeapp.generated.resources.event_type_tournament
import ofcapp.composeapp.generated.resources.event_type_training
import ofcapp.composeapp.generated.resources.events_on
import ofcapp.composeapp.generated.resources.month_april
import ofcapp.composeapp.generated.resources.month_august
import ofcapp.composeapp.generated.resources.month_december
import ofcapp.composeapp.generated.resources.month_february
import ofcapp.composeapp.generated.resources.month_january
import ofcapp.composeapp.generated.resources.month_july
import ofcapp.composeapp.generated.resources.month_june
import ofcapp.composeapp.generated.resources.month_march
import ofcapp.composeapp.generated.resources.month_may
import ofcapp.composeapp.generated.resources.month_november
import ofcapp.composeapp.generated.resources.month_october
import ofcapp.composeapp.generated.resources.month_september
import ofcapp.composeapp.generated.resources.next_month
import ofcapp.composeapp.generated.resources.no_entries
import ofcapp.composeapp.generated.resources.previous_month
import ofcapp.composeapp.generated.resources.time_prefix
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamCalendarScreen(viewModel: TeamCalendarScreenViewModel) {
    TrackScreenView(AnalyticsScreen.TEAM_CALENDAR)

    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }
    val today =
        remember {
            Clock.System
                .now()
                .toLocalDateTime(TimeZone.currentSystemDefault())
                .date
        }

    LaunchedEffect(state.errorMessage) {
        val msg = state.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.onEvent(TeamCalendarScreenEvent.ConsumeError)
    }

    TeamCalendarScreenContent(
        state = state,
        today = today,
        snackbarHostState = snackbarHostState,
        onMonthNavigated = { direction ->
            AnalyticsManager.logEvent(
                eventName = TeamCalendarAnalyticsEvent.MONTH_NAVIGATED,
                params = mapOf(AnalyticsParamKey.DIRECTION to direction),
            )
        },
        onEvent = { event ->
            when (event) {
                TeamCalendarScreenEvent.OpenCreateEventDialog ->
                    AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.CREATE_DIALOG_OPENED)
                is TeamCalendarScreenEvent.SelectDate ->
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
                is TeamCalendarScreenEvent.DeleteEvent ->
                    AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.EVENT_DELETED)
                is TeamCalendarScreenEvent.ShowParticipants ->
                    AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.PARTICIPANTS_DIALOG_OPENED)
                TeamCalendarScreenEvent.CreateEventForSelectedDate ->
                    AnalyticsManager.logEvent(TeamCalendarAnalyticsEvent.EVENT_CREATE_CONFIRMED)
                else -> Unit
            }
            viewModel.onEvent(event)
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TeamCalendarScreenContent(
    state: TeamCalendarScreenViewState,
    today: LocalDate,
    onEvent: (TeamCalendarScreenEvent) -> Unit,
    onMonthNavigated: (String) -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val isCreateEnabled = state.isCurrentUserHost && state.selectedDate != null
    val spacing = DimensionsImplementation.spacing
    val maxSelectableDate =
        remember(today) {
            today
                .atStartOfDayIn(TimeZone.UTC)
                .plus(DatePeriod(months = 6), TimeZone.UTC)
                .toLocalDateTime(TimeZone.UTC)
                .date
        }
    val minMonthStart = remember(today) { LocalDate(today.year, today.month, 1) }
    val maxMonthStart = remember(maxSelectableDate) { LocalDate(maxSelectableDate.year, maxSelectableDate.month, 1) }
    var visibleMonthStart by remember {
        mutableStateOf(LocalDate(today.year, today.month, 1))
    }

    val currentUserId = state.currentUserId.orEmpty()
    val eventDates = remember(state.allEvents) { state.allEvents.map { it.date }.toSet() }
    val fullyReactedEventDates =
        remember(state.allEvents, currentUserId) {
            state.allEvents
                .groupBy { it.date }
                .mapNotNull { (date, eventsOnDate) ->
                    val hasReactedToAllEvents =
                        eventsOnDate.all { event ->
                            event.likes.any { it.userId == currentUserId } || event.dislikes.any { it.userId == currentUserId }
                        }
                    if (hasReactedToAllEvents) date else null
                }.toSet()
        }
    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (isCreateEnabled) {
                FloatingActionButton(
                    shape = CircleShape,
                    modifier = Modifier.padding(bottom = (LocalFloatingBottomBarInset.current - 32.dp).coerceAtLeast(0.dp)),
                    onClick = {
                        if (isCreateEnabled) {
                            onEvent(TeamCalendarScreenEvent.OpenCreateEventDialog)
                        }
                    },
                    containerColor = AppColors.PrimaryColor,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(Icons.Default.Add, contentDescription = stringResource(Res.string.event_add))
                }
            }
        },
    ) {
        LazyColumn(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(bottom = LocalFloatingBottomBarInset.current),
            contentPadding = PaddingValues(spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(spacing.spacingS),
        ) {
            item {
                TeamCalendarMonthHeader(
                    monthStart = visibleMonthStart,
                    canGoPrevious = visibleMonthStart > minMonthStart,
                    canGoNext = visibleMonthStart < maxMonthStart,
                    onPrevious = {
                        onMonthNavigated(AnalyticsParamValue.PREVIOUS)
                        visibleMonthStart = shiftMonth(visibleMonthStart, -1)
                    },
                    onNext = {
                        onMonthNavigated(AnalyticsParamValue.NEXT)
                        visibleMonthStart = shiftMonth(visibleMonthStart, 1)
                    },
                )
            }

            item {
                TeamCalendarGrid(
                    monthStart = visibleMonthStart,
                    currentUserId = currentUserId,
                    selectedDate = state.selectedDate,
                    eventDates = eventDates,
                    fullyReactedEventDates = fullyReactedEventDates,
                    selectedDayEvents = state.selectedDayEvents,
                    isCurrentUserHost = state.isCurrentUserHost,
                    today = today,
                    maxSelectableDate = maxSelectableDate,
                    onDateSelected = { date ->
                        onEvent(TeamCalendarScreenEvent.SelectDate(date))
                    },
                    onLikeClick = { eventId ->
                        onEvent(TeamCalendarScreenEvent.ToggleLike(eventId))
                    },
                    onDislikeClick = { eventId ->
                        onEvent(TeamCalendarScreenEvent.ToggleDislike(eventId))
                    },
                    onDeleteClick = { eventId ->
                        onEvent(TeamCalendarScreenEvent.DeleteEvent(eventId))
                    },
                    onParticipantsClick = { eventId ->
                        onEvent(TeamCalendarScreenEvent.ShowParticipants(eventId))
                    },
                )
            }
        }
    }

    TeamCalendarDialogs(state = state, onEvent = onEvent)
}

@Composable
private fun TeamCalendarDialogs(
    state: TeamCalendarScreenViewState,
    onEvent: (TeamCalendarScreenEvent) -> Unit,
) {
    if (state.isCreateDialogOpen) {
        TeamCreateEventBottomSheet(
            draft = state.createDraft,
            onTypeChange = { type -> onEvent(TeamCalendarScreenEvent.SetDraftType(type)) },
            onHourChange = { hour -> onEvent(TeamCalendarScreenEvent.SetDraftHour(hour)) },
            onMinuteChange = { minute -> onEvent(TeamCalendarScreenEvent.SetDraftMinute(minute)) },
            onDismiss = { onEvent(TeamCalendarScreenEvent.DismissCreateEventDialog) },
            onCreate = { onEvent(TeamCalendarScreenEvent.CreateEventForSelectedDate) },
        )
    }

    val participantsTitle = state.participantsDialogTitle
    if (participantsTitle != null) {
        AlertDialog(
            onDismissRequest = { onEvent(TeamCalendarScreenEvent.DismissParticipantsDialog) },
            title = { Text(text = participantsTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val agreeNames = state.participantsDialogAgreeNames
                    val disagreeNames = state.participantsDialogDisagreeNames

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = "Zugesagt (${agreeNames.size})", style = MaterialTheme.typography.titleSmall)
                        if (agreeNames.isEmpty()) {
                            Text(stringResource(Res.string.no_entries))
                        } else {
                            agreeNames.forEach { name ->
                                Text(text = "- $name", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(text = "Abgesagt (${disagreeNames.size})", style = MaterialTheme.typography.titleSmall)
                        if (disagreeNames.isEmpty()) {
                            Text(stringResource(Res.string.no_entries))
                        } else {
                            disagreeNames.forEach { name ->
                                Text(text = "- $name", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { onEvent(TeamCalendarScreenEvent.DismissParticipantsDialog) }) {
                    Text(stringResource(Res.string.button_close))
                }
            },
        )
    }
}

@Composable
private fun TeamCalendarEventCard(
    event: CalendarEventUiModel,
    currentUserId: String,
    canDelete: Boolean,
    onDeleteClick: () -> Unit,
    onLikeClick: () -> Unit,
    onDislikeClick: () -> Unit,
    onParticipantsClick: () -> Unit,
) {
    val spacing = DimensionsImplementation.spacing
    val userHasLiked = event.likes.any { it.userId == currentUserId }
    val userHasDisliked = event.dislikes.any { it.userId == currentUserId }

    AppCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
            Modifier.fillMaxWidth().padding(
                start = spacing.spacingS,
                end = spacing.spacingS,
                top = spacing.spacingXS,
                bottom = spacing.spacingS,
            ),
            verticalArrangement = Arrangement.Top,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = getEventTypeName(event.type),
                        style = AppTextStyles.bodyMedium(),
                    )
                    Spacer(modifier = Modifier.width(spacing.spacingS))
                    Icon(
                        tint =
                        when (event.type) {
                            CalendarEventType.STREAM -> AppColors.AccentBlue
                            CalendarEventType.FRIENDLY_MATCH -> AppColors.PrimaryColor
                            CalendarEventType.TRAINING -> AppColors.PrimaryColor
                            CalendarEventType.LEAGUE_MATCH -> AppColors.AccentAmber
                            CalendarEventType.PLAY_OFFS -> AppColors.PrimaryColor
                            CalendarEventType.TOURNAMENT -> AppColors.PrimaryColor
                        },
                        imageVector =
                        when (event.type) {
                            CalendarEventType.STREAM -> Icons.Filled.LiveTv
                            CalendarEventType.FRIENDLY_MATCH -> Icons.Filled.Handshake
                            CalendarEventType.TRAINING -> Icons.Filled.FitnessCenter
                            CalendarEventType.LEAGUE_MATCH -> Icons.Filled.EmojiEvents
                            CalendarEventType.PLAY_OFFS -> Icons.Filled.Timer
                            CalendarEventType.TOURNAMENT -> Icons.Filled.Groups
                        },
                        contentDescription = null,
                    )
                }

                if (canDelete) {
                    IconButton(onClick = onDeleteClick) {
                        Icon(Icons.Rounded.Cancel, contentDescription = stringResource(Res.string.delete_entry))
                    }
                }
            }
            Spacer(modifier = Modifier.height(spacing.spacingXXS))
            Text(
                text = stringResource(Res.string.time_prefix) + "${event.time.hour.to2Digits()}:${event.time.minute.to2Digits()}",
                style = AppTextStyles.bodyMedium(),
            )
            Spacer(modifier = Modifier.height(spacing.spacingXS))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.spacingM)) {
                    // Like-Button
                    Row(
                        modifier = Modifier.clickable(onClick = onLikeClick),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (userHasLiked) Icons.Default.ThumbUp else Icons.Outlined.ThumbUp,
                            contentDescription = stringResource(Res.string.agree),
                            tint = if (userHasLiked) AppColors.AccentBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "${event.likes.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (userHasLiked) AppColors.AccentBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    // Dislike-Button
                    Row(
                        modifier = Modifier.clickable(onClick = onDislikeClick),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = if (userHasDisliked) Icons.Default.ThumbDown else Icons.Outlined.ThumbDown,
                            contentDescription = stringResource(Res.string.disagree),
                            tint = if (userHasDisliked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "${event.dislikes.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (userHasDisliked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = onParticipantsClick, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.People,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TeamCreateEventBottomSheet(
    draft: CreateEventDraft,
    onTypeChange: (CalendarEventType) -> Unit,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    onCreate: () -> Unit,
) {
    val spacing = DimensionsImplementation.spacing
    var isTypeMenuExpanded by remember { mutableStateOf(false) }

    val sheetState =
        rememberModalBottomSheetState(
            skipPartiallyExpanded = true,
        )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.spacingM),
        ) {
            Text(
                stringResource(Res.string.create_team_event),
                style = AppTextStyles.headlineSmall(),
                textAlign = TextAlign.Center,
            )

            ExposedDropdownMenuBox(
                expanded = isTypeMenuExpanded,
                onExpandedChange = { isTypeMenuExpanded = it },
            ) {
                OutlinedTextField(
                    colors =
                    TextFieldDefaults.colors(
                        focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                    ),
                    value = getEventTypeName(draft.type),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(Res.string.event_type_label)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isTypeMenuExpanded) },
                    modifier =
                    Modifier
                        .menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = isTypeMenuExpanded,
                    containerColor = MaterialTheme.colorScheme.surface,
                    onDismissRequest = { isTypeMenuExpanded = false },
                ) {
                    CalendarEventType.entries.sortedBy { it.name }.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(getEventTypeName(type)) },
                            onClick = {
                                onTypeChange(type)
                                isTypeMenuExpanded = false
                            },
                        )
                    }
                }
            }

            Text(
                stringResource(Res.string.choose_time_label),
                style = AppTextStyles.bodyLarge(),
                textAlign = TextAlign.Center,
            )

            ScrollableTimePicker(
                modifier = Modifier.fillMaxWidth(),
                initialHour = draft.hour,
                initialMinute = draft.minute,
                onTimeChanged = { hour, minute ->
                    onHourChange(hour)
                    onMinuteChange(minute)
                },
            )

            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(top = spacing.spacingM),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.button_cancel))
                }
                TextButton(onClick = onCreate) {
                    Text(stringResource(Res.string.button_create))
                }
            }
        }
    }
}

@Composable
private fun TeamCalendarMonthHeader(
    monthStart: LocalDate,
    canGoPrevious: Boolean,
    canGoNext: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrevious, enabled = canGoPrevious) {
            Icon(Icons.Default.ChevronLeft, contentDescription = stringResource(Res.string.previous_month))
        }
        Text(
            text = "${getMonthName(monthStart.month)} ${monthStart.year}",
            style = MaterialTheme.typography.titleMedium,
        )
        IconButton(onClick = onNext, enabled = canGoNext) {
            Icon(Icons.Default.ChevronRight, contentDescription = stringResource(Res.string.next_month))
        }
    }
}

@Composable
fun TeamCalendarGrid(
    monthStart: LocalDate,
    currentUserId: String,
    selectedDate: LocalDate?,
    eventDates: Set<LocalDate>,
    fullyReactedEventDates: Set<LocalDate>,
    selectedDayEvents: List<CalendarEventUiModel>,
    isCurrentUserHost: Boolean,
    today: LocalDate,
    maxSelectableDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onLikeClick: (String) -> Unit,
    onDislikeClick: (String) -> Unit,
    onDeleteClick: (String) -> Unit,
    onParticipantsClick: (String) -> Unit,
) {
    val spacing = DimensionsImplementation.spacing
    val calendarCells = remember(monthStart) { buildMonthCells(monthStart) }

    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(spacing.spacingXS),
        verticalArrangement = Arrangement.spacedBy(spacing.spacingXXS),
    ) {
        // Kopfzeile: Wochentage
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            weekDayLabels().forEach { label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Grid-Zeilen
        calendarCells.chunked(7).forEach { week ->
            val isSelectedWeek = week.any { it == selectedDate }

            Column(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = tween(300)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.spacingXXS),
                ) {
                    week.forEach { date ->
                        if (date == null) {
                            Box(modifier = Modifier.weight(1f).height(42.dp))
                        } else {
                            val hasEvent = date in eventDates
                            val hasReactedToAllEvents = date in fullyReactedEventDates
                            val isSelected = date == selectedDate
                            val isToday = date == today
                            val isOutOfRange = date !in today..maxSelectableDate

                            Box(
                                modifier =
                                Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            isSelected -> AppColors.PrimaryColor
                                            hasEvent -> AppColors.PrimaryContainerColor.copy(alpha = 0.45f)
                                            else -> Color.Transparent
                                        },
                                    ).border(
                                        width = 1.dp,
                                        color = if (isToday) AppColors.PrimaryColor else Color.Transparent,
                                        shape = RoundedCornerShape(8.dp),
                                    ).clickable(enabled = !isOutOfRange) { onDateSelected(date) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = date.day.toString(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color =
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            isOutOfRange -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                            else -> MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                    if (hasEvent) {
                                        Box(
                                            modifier =
                                            Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (hasReactedToAllEvents) {
                                                        AppColors.PrimaryColor
                                                    } else {
                                                        AppColors.WarningColor
                                                    },
                                                ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Animierter Bereich für Events unter der Woche
                AnimatedVisibility(
                    visible = isSelectedWeek && selectedDayEvents.isNotEmpty(),
                    enter = fadeIn(tween(300)),
                    exit = fadeOut(tween(250)),
                ) {
                    Column(
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = spacing.spacingXXS),
                        verticalArrangement = Arrangement.spacedBy(spacing.spacingXS),
                    ) {
                        Text(
                            text = stringResource(Res.string.events_on) + " " + (selectedDate?.let { formatDate(it) } ?: ""),
                            style = AppTextStyles.titleSmallSemiBold(),
                        )
                        selectedDayEvents.forEach { event ->
                            TeamCalendarEventCard(
                                event = event,
                                currentUserId = currentUserId,
                                canDelete = isCurrentUserHost,
                                onDeleteClick = { onDeleteClick(event.id) },
                                onLikeClick = { onLikeClick(event.id) },
                                onDislikeClick = { onDislikeClick(event.id) },
                                onParticipantsClick = { onParticipantsClick(event.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun weekDayLabels(): List<String> = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")

private fun buildMonthCells(monthStart: LocalDate): List<LocalDate?> {
    val leadingEmpty = monthStart.dayOfWeek.isoDayNumber - 1
    val nextMonthStart = shiftMonth(monthStart, 1)
    val daysInMonth = nextMonthStart.minus(DatePeriod(days = 1)).day

    val cells = mutableListOf<LocalDate?>()
    repeat(leadingEmpty) { cells.add(null) }
    for (day in 1..daysInMonth) {
        cells.add(LocalDate(monthStart.year, monthStart.month, day))
    }

    val trailing = (7 - (cells.size % 7)).let { if (it == 7) 0 else it }
    repeat(trailing) { cells.add(null) }
    return cells
}

private fun shiftMonth(
    start: LocalDate,
    deltaMonths: Int,
): LocalDate {
    val shiftedInstant = start.atStartOfDayIn(TimeZone.UTC).plus(DatePeriod(months = deltaMonths), TimeZone.UTC)
    val shiftedDate = shiftedInstant.toLocalDateTime(TimeZone.UTC).date
    return LocalDate(shiftedDate.year, shiftedDate.month, 1)
}

@Composable
private fun getMonthName(month: Month): String = stringResource(
    when (month) {
        Month.JANUARY -> Res.string.month_january
        Month.FEBRUARY -> Res.string.month_february
        Month.MARCH -> Res.string.month_march
        Month.APRIL -> Res.string.month_april
        Month.MAY -> Res.string.month_may
        Month.JUNE -> Res.string.month_june
        Month.JULY -> Res.string.month_july
        Month.AUGUST -> Res.string.month_august
        Month.SEPTEMBER -> Res.string.month_september
        Month.OCTOBER -> Res.string.month_october
        Month.NOVEMBER -> Res.string.month_november
        Month.DECEMBER -> Res.string.month_december
    },
)

private fun formatDate(date: LocalDate): String =
    "${date.day.toString().padStart(2, '0')}.${date.month.number.toString().padStart(2, '0')}.${date.year}"

@Composable
private fun getEventTypeName(type: CalendarEventType): String = stringResource(
    when (type) {
        CalendarEventType.STREAM -> Res.string.event_type_stream
        CalendarEventType.FRIENDLY_MATCH -> Res.string.event_type_friendly_match
        CalendarEventType.TRAINING -> Res.string.event_type_training
        CalendarEventType.LEAGUE_MATCH -> Res.string.event_type_league_match
        CalendarEventType.PLAY_OFFS -> Res.string.event_type_play_offs
        CalendarEventType.TOURNAMENT -> Res.string.event_type_tournament
    },
)

private fun Int.to2Digits(): String = toString().padStart(2, '0')

@ComponentPreviews
@Composable
private fun TeamCalendarMonthHeaderPreview() {
    AppPreview {
        TeamCalendarMonthHeader(
            monthStart = LocalDate(2026, Month.JULY, 1),
            canGoPrevious = true,
            canGoNext = true,
            onPrevious = {},
            onNext = {},
        )
    }
}

@ComponentPreviews
@Composable
private fun TeamCalendarEventCardPreview() {
    AppPreview {
        TeamCalendarEventCard(
            event = previewTeamCalendarEvent,
            currentUserId = "Alex",
            canDelete = true,
            onDeleteClick = {},
            onLikeClick = {},
            onDislikeClick = {},
            onParticipantsClick = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun TeamCalendarGridPreview() {
    val monthStart = LocalDate(2026, Month.JULY, 1)
    val today = LocalDate(2026, Month.JULY, 10)
    val selectedDate = LocalDate(2026, Month.JULY, 12)
    AppPreview {
        TeamCalendarGrid(
            monthStart = monthStart,
            currentUserId = "Alex",
            selectedDate = selectedDate,
            eventDates = setOf(selectedDate),
            fullyReactedEventDates = setOf(selectedDate),
            selectedDayEvents = listOf(previewTeamCalendarEvent),
            isCurrentUserHost = true,
            today = today,
            maxSelectableDate = LocalDate(2026, Month.DECEMBER, 31),
            onDateSelected = {},
            onLikeClick = {},
            onDislikeClick = {},
            onDeleteClick = {},
            onParticipantsClick = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun TeamCreateEventBottomSheetPreview() {
    AppPreview {
        TeamCreateEventBottomSheet(
            draft =
            CreateEventDraft(
                type = CalendarEventType.TRAINING,
                hour = 20,
                minute = 0,
            ),
            onTypeChange = {},
            onHourChange = {},
            onMinuteChange = {},
            onDismiss = {},
            onCreate = {},
        )
    }
}

private val previewTeamCalendarEvent =
    CalendarEventUiModel(
        id = "preview-event",
        type = CalendarEventType.LEAGUE_MATCH,
        date = LocalDate(2026, Month.JULY, 12),
        time = kotlinx.datetime.LocalTime(20, 0),
        createdByUserId = "Alex",
        likes =
        listOf(
            CalendarEventParticipantUiModel(userId = "Alex", userName = "Alex"),
            CalendarEventParticipantUiModel(userId = "Sam", userName = "Sam"),
        ),
        dislikes =
        listOf(
            CalendarEventParticipantUiModel(userId = "Jordan", userName = "Jordan"),
        ),
    )

private fun previewCalendarState() = TeamCalendarScreenViewState(
    currentUserId = "Alex",
    selectedDate = previewTeamCalendarEvent.date,
    allEvents = listOf(previewTeamCalendarEvent),
    selectedDayEvents = listOf(previewTeamCalendarEvent),
    isCurrentUserHost = true,
    isHostStatusResolved = true,
    isLoading = false,
)

@ScreenPreviews
@Composable
private fun TeamCalendarScreenPreview() {
    AppPreview { TeamCalendarScreenContent(previewCalendarState(), LocalDate(2026, 7, 10), {}) }
}

@ScreenPreviews
@Composable
private fun TeamCalendarPlayerScreenPreview() {
    AppPreview { TeamCalendarScreenContent(previewCalendarState().copy(isCurrentUserHost = false), LocalDate(2026, 7, 10), {}) }
}

@ScreenPreviews
@Composable
private fun TeamCalendarEmptyScreenPreview() {
    AppPreview {
        TeamCalendarScreenContent(
            TeamCalendarScreenViewState(selectedDate = LocalDate(2026, 7, 10), isLoading = false),
            LocalDate(2026, 7, 10),
            {},
        )
    }
}

@ScreenPreviews
@Composable
private fun TeamCalendarParticipantsDialogPreview() {
    AppPreview {
        TeamCalendarScreenContent(
            previewCalendarState().copy(
                participantsDialogTitle = "Ligaspiel",
                participantsDialogAgreeNames = listOf("Alex", "Sam"),
                participantsDialogDisagreeNames = listOf("Jordan"),
            ),
            LocalDate(2026, 7, 10),
            {},
        )
    }
}
