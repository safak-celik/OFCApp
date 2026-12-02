package com.example.ofcapp.presentation.teamcalendar.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ofcapp.presentation.teamcalendar.TeamCalendarPreviewData
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import kotlinx.datetime.LocalDate
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.button_close
import ofcapp.composeapp.generated.resources.calendar_choose_date
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TeamEventDateField(
    today: LocalDate,
    selectedDate: LocalDate?,
    enabled: Boolean,
    onDateSelected: (LocalDate) -> Unit,
    onMonthNavigated: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pickerOpen by remember(enabled) { mutableStateOf(false) }
    Surface(
        onClick = { pickerOpen = true },
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        color = if (enabled) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        contentColor = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        border = BorderStroke(
            1.dp,
            if (enabled) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outline.copy(alpha = 0.38f),
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = null,
                tint = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            )
            Text(
                text = selectedDate?.let { calendarEventDateLabel(it, today) } ?: stringResource(Res.string.calendar_choose_date),
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
            )
        }
    }
    if (pickerOpen) {
        DatePickerDialog(
            onDismissRequest = { pickerOpen = false },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { pickerOpen = false }) {
                    Text(stringResource(Res.string.button_close))
                }
            },
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                Text(
                    stringResource(Res.string.calendar_choose_date),
                    modifier = Modifier.padding(bottom = 12.dp),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TeamEventDatePicker(
                    today = today,
                    selectedDate = selectedDate,
                    onDateSelected = {
                        onDateSelected(it)
                        pickerOpen = false
                    },
                    onMonthNavigated = onMonthNavigated,
                )
            }
        }
    }
}

@ComponentPreviews
@Composable
private fun TeamEventDateFieldPreview() {
    AppPreview {
        TeamEventDateField(TeamCalendarPreviewData.today, TeamCalendarPreviewData.event.date, true, {}, {})
    }
}

@ComponentPreviews
@Composable
private fun TeamEventDateFieldEmptyPreview() {
    AppPreview {
        TeamEventDateField(TeamCalendarPreviewData.today, null, true, {}, {})
    }
}
