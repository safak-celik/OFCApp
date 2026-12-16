package com.example.clubsrating.presentation.teamcalendar.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock.System

@Composable
fun WheelNumberPicker(
    items: List<Int>,
    initialValue: Int,
    onValueChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemHeight: Dp = 48.dp,
    enabled: Boolean = true,
) {
    require(items.isNotEmpty()) { "items darf nicht leer sein." }

    // Zyklisches Scrollen: wir nutzen eine sehr grosse virtuelle Liste.
    val initialIndex = items.indexOf(initialValue).coerceAtLeast(0)
    val virtualCount = Int.MAX_VALUE
    val middle = virtualCount / 2
    val alignedMiddle = middle - (middle % items.size)
    val startIndex = alignedMiddle + initialIndex

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = startIndex)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)
    val currentOnValueChanged by rememberUpdatedState(onValueChanged)
    val isEnabled by rememberUpdatedState(enabled)

    // Beobachte den aktuell zentrierten Index und melde ihn an die UI zurück
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { index ->
                if (isEnabled) currentOnValueChanged(items[index.mod(items.size)])
            }
    }

    Box(
        modifier = modifier.height(itemHeight * 3),
        contentAlignment = Alignment.Center,
    ) {
        // Optionale Hintergrund-Box für das ausgewählte Element in der Mitte
        Box(
            modifier =
            Modifier
                .fillMaxWidth()
                .height(itemHeight)
                .background(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(8.dp),
                ),
        )

        // paddingValues sorgen dafür, dass das erste und letzte Element in die Mitte scrollen können
        LazyColumn(
            state = listState,
            flingBehavior = flingBehavior,
            userScrollEnabled = enabled,
            contentPadding = PaddingValues(vertical = itemHeight),
            modifier = Modifier.matchParentSize(),
        ) {
            items(virtualCount) { index ->
                val item = items[index.mod(items.size)]

                // Optisches Feedback: Das mittlere Element ist fett und dunkel, die anderen blass
                val isSelected by remember {
                    derivedStateOf { listState.firstVisibleItemIndex == index }
                }

                Box(
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(itemHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        // padStart(2, '0') macht aus '9' eine '09' (Multiplatform-Alternative zu String.format)
                        text = item.toString().padStart(2, '0'),
                        fontSize = if (isSelected) 24.sp else 20.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.alpha(if (isSelected) 1f else 0.5f),
                    )
                }
            }
        }
    }
}

@Composable
fun ScrollableTimePicker(
    modifier: Modifier = Modifier,
    initialHour: Int? = null,
    initialMinute: Int? = null,
    enabled: Boolean = true,
    onTimeChanged: (hour: Int, minute: Int) -> Unit,
) {
    // Einmalig die aktuelle Uhrzeit beim Mounten holen
    val currentLocalTime =
        remember {
            System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        }

    val resolvedInitialHour = (initialHour ?: currentLocalTime.hour).coerceIn(0, 23)
    val resolvedInitialMinute = (initialMinute ?: currentLocalTime.minute).coerceIn(0, 59).roundToNearestFive()

    var selectedHour by remember(resolvedInitialHour) { mutableStateOf(resolvedInitialHour) }
    var selectedMinute by remember(resolvedInitialMinute) { mutableStateOf(resolvedInitialMinute) }

    // Generiere die Listen für 24h und 5-Minuten-Schritte
    val hours = remember { (0..23).toList() }
    val minutes = remember { (0..55 step 5).toList() }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Stunden-Rad
        WheelNumberPicker(
            items = hours,
            initialValue = selectedHour,
            onValueChanged = {
                selectedHour = it
                onTimeChanged(selectedHour, selectedMinute)
            },
            modifier = Modifier.weight(1f),
            enabled = enabled,
        )

        // Doppelpunkt-Trenner
        Text(
            text = ":",
            fontSize = 32.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = DimensionsImplementation.spacing.spacingS),
        )

        // Minuten-Rad
        WheelNumberPicker(
            items = minutes,
            initialValue = selectedMinute,
            onValueChanged = {
                selectedMinute = it
                onTimeChanged(selectedHour, selectedMinute)
            },
            modifier = Modifier.weight(1f),
            enabled = enabled,
        )
    }
}

private fun Int.roundToNearestFive(): Int {
    val rounded = ((this + 2) / 5) * 5
    return if (rounded == 60) 0 else rounded
}

@ComponentPreviews
@Composable
private fun WheelNumberPickerPreview() {
    AppPreview {
        val hours = remember { (0..23).toList() }
        WheelNumberPicker(
            items = hours,
            initialValue = 12,
            onValueChanged = {},
        )
    }
}

@ComponentPreviews
@Composable
private fun ScrollableTimePickerPreview() {
    AppPreview {
        ScrollableTimePicker(
            initialHour = 20,
            initialMinute = 30,
            onTimeChanged = { _, _ -> },
        )
    }
}
