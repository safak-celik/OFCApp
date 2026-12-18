package com.example.clubsrating.presentation.teamcalendar.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import kotlinx.datetime.LocalDate

/** The day of an event as a small tile with the month on top, so the date can be found at a glance in a list. */
@Composable
internal fun CalendarDateBlock(
    date: LocalDate,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .background(tint.copy(alpha = 0.12f), MaterialTheme.shapes.medium),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy((-2).dp),
        ) {
            Text(
                text = calendarMonthLabel(date.month).take(3).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tint,
            )
            Text(
                text = date.day.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = tint,
            )
        }
    }
}

@ComponentPreviews
@Composable
private fun CalendarDateBlockPreview() {
    AppPreview {
        androidx.compose.foundation.layout.Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CalendarDateBlock(LocalDate(2026, 12, 7), MaterialTheme.colorScheme.primary)
            CalendarDateBlock(LocalDate(2026, 3, 28), MaterialTheme.colorScheme.error)
        }
    }
}
