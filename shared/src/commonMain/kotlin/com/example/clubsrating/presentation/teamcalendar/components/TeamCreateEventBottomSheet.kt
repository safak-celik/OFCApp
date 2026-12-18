package com.example.clubsrating.presentation.teamcalendar.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.button_cancel
import clubsrating.composeapp.generated.resources.calendar_choose_date
import clubsrating.composeapp.generated.resources.calendar_create_action
import clubsrating.composeapp.generated.resources.calendar_creating
import clubsrating.composeapp.generated.resources.choose_time_label
import clubsrating.composeapp.generated.resources.create_team_event
import clubsrating.composeapp.generated.resources.event_type_label
import com.example.clubsrating.components.AppModalBottomSheet
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.components.buttons.SecondaryButton
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.presentation.teamcalendar.CalendarEventType
import com.example.clubsrating.presentation.teamcalendar.CreateEventDraft
import com.example.clubsrating.presentation.teamcalendar.TeamCalendarPreviewData
import com.example.clubsrating.presentation.teamcalendar.isValid
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import kotlinx.datetime.LocalDate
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
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        confirmValueChange = { it != SheetValue.Hidden || !saving },
    )
    AppModalBottomSheet(
        onDismissRequest = { if (!isCreating) onDismiss() },
        sheetState = sheetState,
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
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.weight(1f, fill = false)
                .verticalScroll(scrollState)
                .padding(horizontal = spacing.spacingM),
            verticalArrangement = Arrangement.spacedBy(spacing.spacingM),
        ) {
            Text(
                stringResource(Res.string.create_team_event),
                modifier = Modifier.semantics {
                    heading()
                },
                style = MaterialTheme.typography.headlineSmall,
            )
            Column(verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS)) {
                Text(stringResource(Res.string.calendar_choose_date), style = MaterialTheme.typography.titleMedium)
            }
            TeamEventDateField(
                today = today,
                selectedDate = draft.date,
                onDateSelected = onDateChange,
                enabled = !isCreating,
                onMonthNavigated = onMonthNavigated,
            )
            Text(stringResource(Res.string.choose_time_label), style = MaterialTheme.typography.titleMedium)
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
            EventTypePicker(type = draft.type, enabled = !isCreating, onTypeChange = onTypeChange)
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(spacing.spacingM),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            if (errorMessage != null) {
                Text(
                    errorMessage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = DimensionsImplementation.spacing.spacingXXS)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            PrimaryButton(
                text = stringResource(if (isCreating) Res.string.calendar_creating else Res.string.calendar_create_action),
                enabled = !isCreating && draft.isValid(today),
                onClick = onCreate,
            )
            SecondaryButton(
                text = stringResource(Res.string.button_cancel),
                onClick = onDismiss,
                enabled = !isCreating,
            )
        }
    }
}

@Composable
private fun EventTypePicker(
    type: CalendarEventType,
    enabled: Boolean,
    onTypeChange: (CalendarEventType) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val glassContainerColor = appDesignStyle().surfaceColor
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { if (enabled) expanded = it },
    ) {
        OutlinedTextField(
            value = calendarEventTypeLabel(type),
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            label = { Text(stringResource(Res.string.event_type_label)) },
            leadingIcon = { Icon(type.icon(), contentDescription = null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = MaterialTheme.shapes.medium,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = glassContainerColor,
                unfocusedContainerColor = glassContainerColor,
                disabledContainerColor = glassContainerColor,
                errorContainerColor = glassContainerColor,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = glassContainerColor,
            shape = MaterialTheme.shapes.medium,
            tonalElevation = DimensionsImplementation.spacing.spacing3XS,
            shadowElevation = DimensionsImplementation.spacing.spacingXXS,
        ) {
            CalendarEventType.entries.sortedBy { it.name }.forEach { option ->
                DropdownMenuItem(
                    text = { Text(calendarEventTypeLabel(option)) },
                    leadingIcon = { Icon(option.icon(), contentDescription = null) },
                    enabled = enabled,
                    onClick = {
                        onTypeChange(option)
                        expanded = false
                    },
                    modifier = Modifier.focusRing(RectangleShape),
                )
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
