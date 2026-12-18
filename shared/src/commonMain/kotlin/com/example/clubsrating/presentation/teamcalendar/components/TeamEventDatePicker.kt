package com.example.clubsrating.presentation.teamcalendar.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.next_month
import clubsrating.composeapp.generated.resources.previous_month
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.presentation.teamcalendar.TeamCalendarPreviewData
import com.example.clubsrating.presentation.teamcalendar.maxCalendarDate
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun TeamEventDatePicker(
    today: LocalDate,
    selectedDate: LocalDate?,
    onDateSelected: (LocalDate) -> Unit,
    enabled: Boolean = true,
    onMonthNavigated: (Boolean) -> Unit,
) {
    val maxDate = remember(today) { maxCalendarDate(today) }
    val minMonth = remember(today) { LocalDate(today.year, today.month, 1) }
    val maxMonth = remember(maxDate) { LocalDate(maxDate.year, maxDate.month, 1) }
    var month by remember(today) {
        mutableStateOf(selectedDate?.let { LocalDate(it.year, it.month, 1) } ?: minMonth)
    }
    val weeks = remember(month) { calendarMonthCells(month).chunked(7) }
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(DimensionsImplementation.spacing.spacingXXS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        month = month.minus(DatePeriod(months = 1))
                        onMonthNavigated(false)
                    },
                    enabled = enabled && month > minMonth,
                    modifier = Modifier.focusRing(CircleShape),
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(Res.string.previous_month))
                }
                Text(
                    "${calendarMonthLabel(month.month)} ${month.year}",
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleSmall,
                )
                IconButton(
                    onClick = {
                        month = month.plus(DatePeriod(months = 1))
                        onMonthNavigated(true)
                    },
                    enabled = enabled && month < maxMonth,
                    modifier = Modifier.focusRing(CircleShape),
                ) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(Res.string.next_month))
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                DayOfWeek.entries.forEach { day ->
                    Text(
                        calendarDayLabel(day),
                        modifier = Modifier.weight(1f).padding(vertical = DimensionsImplementation.spacing.spacing3XS),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            weeks.forEach { week ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing4XS)) {
                    week.forEach { date ->
                        if (date == null) {
                            Box(modifier = Modifier.weight(1f).heightIn(min = 48.dp))
                        } else {
                            CalendarDay(
                                date = date,
                                selected = date == selectedDate,
                                isToday = date == today,
                                enabled = enabled && date in today..maxDate,
                                onDateSelected = onDateSelected,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarDay(
    date: LocalDate,
    selected: Boolean,
    isToday: Boolean,
    enabled: Boolean,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = calendarDateLabel(date)
    Box(
        modifier = modifier.heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .border(
                1.dp,
                if (isToday && !selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                MaterialTheme.shapes.small,
            )
            .semantics { contentDescription = label }
            .focusRing(RoundedCornerShape(12.dp)).selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = { onDateSelected(date) },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            date.day.toString(),
            style = MaterialTheme.typography.bodyMedium,
            color = when {
                selected -> MaterialTheme.colorScheme.onPrimary
                !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                else -> MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

internal fun calendarMonthCells(monthStart: LocalDate): List<LocalDate?> {
    val leading = monthStart.dayOfWeek.isoDayNumber - 1
    val days = monthStart.plus(DatePeriod(months = 1)).minus(DatePeriod(days = 1)).day
    val cells = List(leading) { null } + (1..days).map { LocalDate(monthStart.year, monthStart.month, it) }
    return cells + List((7 - cells.size % 7) % 7) { null }
}

@ComponentPreviews
@Composable
private fun TeamEventDatePickerPreview() {
    AppPreview {
        TeamEventDatePicker(
            today = TeamCalendarPreviewData.today,
            selectedDate = TeamCalendarPreviewData.event.date,
            onDateSelected = {},
            onMonthNavigated = {},
        )
    }
}
