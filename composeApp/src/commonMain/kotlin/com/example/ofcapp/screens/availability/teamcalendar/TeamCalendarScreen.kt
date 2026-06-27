package com.example.ofcapp.screens.availability.teamcalendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.screens.availability.components.ScrollableTimePicker
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.isAppInDarkTheme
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
import kotlin.time.Clock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamCalendarScreen(viewModel: TeamCalendarViewModel) {
    val state = viewModel.state
    val isCreateEnabled = state.selectedDate != null
    val currentUserId = LoginSessionStore.currentPlayerName
    val spacing = DimensionsImplementation.spacing
    val today = remember { Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date }
    var visibleMonthStart by remember {
        mutableStateOf(LocalDate(today.year, today.month, 1))
    }

    val eventDates = remember(state.allEvents) { state.allEvents.map { it.date }.toSet() }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                modifier = Modifier.padding(bottom = LocalFloatingBottomBarInset.current),
                onClick = {
                    if (isCreateEnabled) {
                        viewModel.onEvent(TeamCalendarEvent.OpenCreateEventDialog)
                    }
                },
                containerColor = if (isCreateEnabled) AppColors.PrimaryGreenDeep else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (!isAppInDarkTheme() && !isCreateEnabled) Color.Black else Color.White,
            ) {
                Icon(Icons.Default.Add, contentDescription = "Event hinzufuegen")
            }
        },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = LocalFloatingBottomBarInset.current),
            contentPadding = PaddingValues(spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(spacing.spacingS),
        ) {
            item {
                TeamCalendarMonthHeader(
                    monthStart = visibleMonthStart,
                    onPrevious = { visibleMonthStart = shiftMonth(visibleMonthStart, -1) },
                    onNext = { visibleMonthStart = shiftMonth(visibleMonthStart, 1) },
                )
            }

            item {
                TeamCalendarGrid(
                    monthStart = visibleMonthStart,
                    selectedDate = state.selectedDate,
                    eventDates = eventDates,
                    selectedDayEvents = state.selectedDayEvents,
                    isCurrentUserHost = state.isCurrentUserHost,
                    currentUserId = currentUserId,
                    today = today,
                    onDateSelected = { date -> viewModel.onEvent(TeamCalendarEvent.SelectDate(date)) },
                    onLikeClick = { eventId -> viewModel.onEvent(TeamCalendarEvent.ToggleLike(eventId)) },
                    onDislikeClick = { eventId -> viewModel.onEvent(TeamCalendarEvent.ToggleDislike(eventId)) },
                    onDeleteClick = { eventId -> viewModel.onEvent(TeamCalendarEvent.DeleteEvent(eventId)) },
                    onLikeLongClick = { eventId ->
                        viewModel.onEvent(TeamCalendarEvent.ShowParticipants(eventId, TeamReactionType.LIKE))
                    },
                    onDislikeLongClick = { eventId ->
                        viewModel.onEvent(TeamCalendarEvent.ShowParticipants(eventId, TeamReactionType.DISLIKE))
                    },
                )
            }

            if (state.selectedDayEvents.isEmpty() && state.selectedDate != null) {
                item {
                    Text(
                        text = "Keine Ereignisse fuer ${formatDate(state.selectedDate)}. Fuege eins hinzu!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (state.isCreateDialogOpen) {
        TeamCreateEventBottomSheet(
            allowedTypes = state.allowedCreateEventTypes,
            draft = state.createDraft,
            onTypeChange = { type -> viewModel.onEvent(TeamCalendarEvent.SetDraftType(type)) },
            onHourChange = { hour -> viewModel.onEvent(TeamCalendarEvent.SetDraftHour(hour)) },
            onMinuteChange = { minute -> viewModel.onEvent(TeamCalendarEvent.SetDraftMinute(minute)) },
            onDismiss = { viewModel.onEvent(TeamCalendarEvent.DismissCreateEventDialog) },
            onCreate = { viewModel.onEvent(TeamCalendarEvent.CreateEventForSelectedDate) },
        )
    }

    if (state.participantsDialogTitle != null) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { viewModel.onEvent(TeamCalendarEvent.DismissParticipantsDialog) },
            title = { Text(text = state.participantsDialogTitle) },
            text = {
                if (state.participantsDialogNames.isEmpty()) {
                    Text("Noch keine Eintraege vorhanden.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        state.participantsDialogNames.forEach { name ->
                            Text(text = "- $name", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.onEvent(TeamCalendarEvent.DismissParticipantsDialog) }) {
                    Text("Schliessen")
                }
            },
        )
    }
}

@Composable
private fun TeamCalendarEventCard(
    event: CalendarEventUiModel,
    canDelete: Boolean,
    onDeleteClick: () -> Unit,
    onLikeClick: () -> Unit,
    onDislikeClick: () -> Unit,
    onLikeLongClick: () -> Unit,
    onDislikeLongClick: () -> Unit,
) {
    val spacing = DimensionsImplementation.spacing
    val currentUserId = LoginSessionStore.currentPlayerName
    val userHasLiked = event.likes.any { it.userId == currentUserId }
    val userHasDisliked = event.dislikes.any { it.userId == currentUserId }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(spacing.spacingXXS),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = event.type.toDisplayName(),
                    style = MaterialTheme.typography.titleSmall,
                )
                if (canDelete) {
                    IconButton(onClick = onDeleteClick) {
                        Icon(Icons.Default.Cancel, contentDescription = "Eintrag loeschen")
                    }
                }
            }
            Text(
                text = "Uhrzeit: ${event.time.hour.to2Digits()}:${event.time.minute.to2Digits()}",
                style = MaterialTheme.typography.bodySmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.spacingS)) {
                // Like-Button
                Row(
                    modifier = Modifier.combinedClickable(
                        onClick = onLikeClick,
                        onLongClick = onLikeLongClick,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (userHasLiked) Icons.Default.ThumbUp else Icons.Outlined.ThumbUp,
                        contentDescription = "Zusagen",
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
                    modifier = Modifier.combinedClickable(
                        onClick = onDislikeClick,
                        onLongClick = onDislikeLongClick,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (userHasDisliked) Icons.Default.ThumbDown else Icons.Outlined.ThumbDown,
                        contentDescription = "Absagen",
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
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TeamCreateEventBottomSheet(
    allowedTypes: List<CalendarEventType>,
    draft: CreateEventDraft,
    onTypeChange: (CalendarEventType) -> Unit,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    onCreate: () -> Unit,
) {
    val spacing = DimensionsImplementation.spacing
    var isTypeMenuExpanded by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(spacing.spacingM),
        ) {
            Text(
                "Neues Team-Event",
                style = AppTextStyles.headlineSmall(),
                textAlign = TextAlign.Center,
            )

            ExposedDropdownMenuBox(
                expanded = isTypeMenuExpanded,
                onExpandedChange = { isTypeMenuExpanded = it },
            ) {
                OutlinedTextField(
                    value = draft.type.toDisplayName(),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Event-Typ") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isTypeMenuExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(),
                )
                ExposedDropdownMenu(
                    expanded = isTypeMenuExpanded,
                    onDismissRequest = { isTypeMenuExpanded = false },
                ) {
                    allowedTypes.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type.toDisplayName()) },
                            onClick = {
                                onTypeChange(type)
                                isTypeMenuExpanded = false
                            },
                        )
                    }
                }
            }

            Text(
                "Wähle die Uhrzeit",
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Abbrechen")
                }
                TextButton(onClick = onCreate) {
                    Text("Erstellen")
                }
            }
        }
    }
}

@Composable
private fun TeamCalendarMonthHeader(
    monthStart: LocalDate,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrevious) {
            Icon(Icons.Default.ChevronLeft, contentDescription = "Vorheriger Monat")
        }
        Text(
            text = "${monthStart.month.toGermanName()} ${monthStart.year}",
            style = MaterialTheme.typography.titleMedium,
        )
        IconButton(onClick = onNext) {
            Icon(Icons.Default.ChevronRight, contentDescription = "Naechster Monat")
        }
    }
}

@Composable
private fun TeamCalendarGrid(
    monthStart: LocalDate,
    selectedDate: LocalDate?,
    eventDates: Set<LocalDate>,
    selectedDayEvents: List<CalendarEventUiModel>,
    isCurrentUserHost: Boolean,
    currentUserId: String,
    today: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onLikeClick: (String) -> Unit,
    onDislikeClick: (String) -> Unit,
    onDeleteClick: (String) -> Unit,
    onLikeLongClick: (String) -> Unit,
    onDislikeLongClick: (String) -> Unit,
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

        calendarCells.chunked(7).forEach { week ->
            val isSelectedWeek = week.any { it == selectedDate }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing.spacingXXS),
            ) {
                week.forEach { date ->
                    if (date == null) {
                        Box(modifier = Modifier.weight(1f).height(42.dp))
                    } else {
                        val hasEvent = date in eventDates
                        val isSelected = date == selectedDate
                        val isToday = date == today

                        Box(
                            modifier =
                            Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        isSelected -> AppColors.PrimaryGreenDeep
                                        hasEvent -> AppColors.PrimaryGreenContainer.copy(alpha = 0.45f)
                                        else -> Color.Transparent
                                    },
                                )
                                .border(
                                    width = if (isToday) 2.dp else 1.dp,
                                    color = if (isToday) AppColors.AccentBlue else Color.Transparent,
                                    shape = RoundedCornerShape(8.dp),
                                )
                                .clickable { onDateSelected(date) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = date.day.toString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                )
                                if (hasEvent) {
                                    Box(
                                        modifier = Modifier.size(6.dp).clip(CircleShape).background(AppColors.AccentBlue),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isSelectedWeek && selectedDayEvents.isNotEmpty() && selectedDate != null) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = spacing.spacingXXS),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(spacing.spacingS),
                        verticalArrangement = Arrangement.spacedBy(spacing.spacingXS),
                    ) {
                        Text(
                            text = "Events am ${formatDate(selectedDate)}",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        selectedDayEvents.forEach { event ->
                            val canDelete = isCurrentUserHost || event.createdByUserId == currentUserId
                            TeamCalendarEventCard(
                                event = event,
                                canDelete = canDelete,
                                onDeleteClick = { onDeleteClick(event.id) },
                                onLikeClick = { onLikeClick(event.id) },
                                onDislikeClick = { onDislikeClick(event.id) },
                                onLikeLongClick = { onLikeLongClick(event.id) },
                                onDislikeLongClick = { onDislikeLongClick(event.id) },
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

private fun Month.toGermanName(): String = when (this) {
    Month.JANUARY -> "Januar"
    Month.FEBRUARY -> "Februar"
    Month.MARCH -> "Maerz"
    Month.APRIL -> "April"
    Month.MAY -> "Mai"
    Month.JUNE -> "Juni"
    Month.JULY -> "Juli"
    Month.AUGUST -> "August"
    Month.SEPTEMBER -> "September"
    Month.OCTOBER -> "Oktober"
    Month.NOVEMBER -> "November"
    Month.DECEMBER -> "Dezember"
}

private fun formatDate(date: LocalDate): String =
    "${date.day.toString().padStart(2, '0')}.${date.month.number.toString().padStart(2, '0')}.${date.year}"

private fun CalendarEventType.toDisplayName(): String = when (this) {
    CalendarEventType.STREAM -> "Stream"
    CalendarEventType.FRIENDLY_MATCH -> "Freundschaftsspiel"
    CalendarEventType.TRAINING -> "Training"
    CalendarEventType.LEAGUE_MATCH -> "Liga Spiel"
    CalendarEventType.PLAY_OFFS -> "Play-Offs"
    CalendarEventType.TOURNAMENT -> "Turnier"
}

private fun Int.to2Digits(): String = toString().padStart(2, '0')
