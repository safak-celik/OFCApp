package com.example.clubsrating.presentation.teamcalendar.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.button_close
import clubsrating.composeapp.generated.resources.calendar_choose_date
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.presentation.teamcalendar.TeamCalendarPreviewData
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import kotlinx.datetime.LocalDate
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
        modifier = modifier.fillMaxWidth().focusRing(MaterialTheme.shapes.medium),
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
            modifier = Modifier.fillMaxWidth().padding(
                horizontal = DimensionsImplementation.spacing.spacingS,
                vertical = DimensionsImplementation.spacing.spacingS,
            ),
            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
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
                TextButton(onClick = { pickerOpen = false }, modifier = Modifier.focusRing(CircleShape)) {
                    Text(stringResource(Res.string.button_close))
                }
            },
        ) {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()).padding(DimensionsImplementation.spacing.spacingS)) {
                Text(
                    stringResource(Res.string.calendar_choose_date),
                    modifier = Modifier.padding(bottom = DimensionsImplementation.spacing.spacingXS),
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
