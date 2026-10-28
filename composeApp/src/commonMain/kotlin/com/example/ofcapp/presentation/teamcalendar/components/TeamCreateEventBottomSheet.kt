package com.example.ofcapp.presentation.teamcalendar.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.presentation.teamcalendar.CalendarEventType
import com.example.ofcapp.presentation.teamcalendar.CreateEventDraft
import com.example.ofcapp.presentation.teamcalendar.TeamCalendarPreviewData
import com.example.ofcapp.presentation.teamcalendar.isValid
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ScreenPreviews
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.button_cancel
import ofcapp.composeapp.generated.resources.calendar_choose_date
import ofcapp.composeapp.generated.resources.calendar_create_action
import ofcapp.composeapp.generated.resources.calendar_creating
import ofcapp.composeapp.generated.resources.calendar_date_hint
import ofcapp.composeapp.generated.resources.calendar_time
import ofcapp.composeapp.generated.resources.choose_time_label
import ofcapp.composeapp.generated.resources.create_team_event
import ofcapp.composeapp.generated.resources.event_type_label
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TeamCreateEventBottomSheet(
    draft: CreateEventDraft,
    today: LocalDate,
    isCreating: Boolean,
    errorMessage: String?,
    onDateChange: (LocalDate) -> Unit,
    onTypeChange: (CalendarEventType) -> Unit,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    onCreate: () -> Unit,
    onMonthNavigated: (Boolean) -> Unit,
) {
    val saving by rememberUpdatedState(isCreating)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden || !saving },
    )
    ModalBottomSheet(
        onDismissRequest = { if (!isCreating) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        TeamCreateEventContent(
            draft = draft,
            today = today,
            isCreating = isCreating,
            errorMessage = errorMessage,
            onDateChange = onDateChange,
            onTypeChange = onTypeChange,
            onHourChange = onHourChange,
            onMinuteChange = onMinuteChange,
            onDismiss = onDismiss,
            onCreate = onCreate,
            onMonthNavigated = onMonthNavigated,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TeamCreateEventContent(
    draft: CreateEventDraft,
    today: LocalDate,
    isCreating: Boolean,
    errorMessage: String?,
    onDateChange: (LocalDate) -> Unit,
    onTypeChange: (CalendarEventType) -> Unit,
    onHourChange: (Int) -> Unit,
    onMinuteChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    onCreate: () -> Unit,
    onMonthNavigated: (Boolean) -> Unit,
    scrollState: ScrollState = rememberScrollState(),
) {
    val spacing = DimensionsImplementation.spacing
    var typeMenuExpanded by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.weight(1f, fill = false)
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.spacingM),
            verticalArrangement = Arrangement.spacedBy(spacing.spacingM),
        ) {
            Text(stringResource(Res.string.create_team_event), style = MaterialTheme.typography.headlineSmall)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(Res.string.calendar_choose_date), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(Res.string.calendar_date_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TeamEventDatePicker(
                today = today,
                selectedDate = draft.date,
                onDateSelected = onDateChange,
                enabled = !isCreating,
                onMonthNavigated = onMonthNavigated,
            )
            draft.date?.let { date ->
                Text(
                    calendarDateLabel(date),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(stringResource(Res.string.choose_time_label), style = MaterialTheme.typography.titleSmall)
            ScrollableTimePicker(
                modifier = Modifier.fillMaxWidth(),
                initialHour = draft.hour,
                initialMinute = draft.minute,
                enabled = !isCreating,
                onTimeChanged = { hour, minute ->
                    onHourChange(hour)
                    onMinuteChange(minute)
                },
            )
            ExposedDropdownMenuBox(
                expanded = typeMenuExpanded,
                onExpandedChange = { if (!isCreating) typeMenuExpanded = it },
            ) {
                OutlinedTextField(
                    value = calendarEventTypeLabel(draft.type),
                    onValueChange = {},
                    readOnly = true,
                    enabled = !isCreating,
                    label = { Text(stringResource(Res.string.event_type_label)) },
                    leadingIcon = { Icon(draft.type.icon(), contentDescription = null) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeMenuExpanded) },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                )
                ExposedDropdownMenu(
                    expanded = typeMenuExpanded,
                    onDismissRequest = { typeMenuExpanded = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                ) {
                    CalendarEventType.entries.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(calendarEventTypeLabel(type)) },
                            leadingIcon = { Icon(type.icon(), contentDescription = null) },
                            enabled = !isCreating,
                            onClick = {
                                onTypeChange(type)
                                typeMenuExpanded = false
                            },
                        )
                    }
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(spacing.spacingM),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                "${calendarEventTypeLabel(draft.type)} · ${stringResource(Res.string.calendar_time, LocalTime(draft.hour, draft.minute).toString())}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (errorMessage != null) {
                Text(
                    errorMessage,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            PrimaryButton(
                text = stringResource(if (isCreating) Res.string.calendar_creating else Res.string.calendar_create_action),
                enabled = !isCreating && draft.isValid(today),
                onClick = onCreate,
            )
            TextButton(onClick = onDismiss, enabled = !isCreating) {
                Text(stringResource(Res.string.button_cancel))
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun TeamCreateEventBottomSheetPreview() {
    AppPreview {
        TeamCreateEventBottomSheet(
            draft = CreateEventDraft(date = TeamCalendarPreviewData.today),
            today = TeamCalendarPreviewData.today,
            isCreating = false,
            errorMessage = null,
            onDateChange = {},
            onTypeChange = {},
            onHourChange = {},
            onMinuteChange = {},
            onDismiss = {},
            onCreate = {},
            onMonthNavigated = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun TeamCreateEventContentPreview() {
    AppPreview {
        TeamCreateEventContent(
            draft = CreateEventDraft(date = TeamCalendarPreviewData.today),
            today = TeamCalendarPreviewData.today,
            isCreating = false,
            errorMessage = null,
            onDateChange = {},
            onTypeChange = {},
            onHourChange = {},
            onMinuteChange = {},
            onDismiss = {},
            onCreate = {},
            onMonthNavigated = {},
        )
    }
}
