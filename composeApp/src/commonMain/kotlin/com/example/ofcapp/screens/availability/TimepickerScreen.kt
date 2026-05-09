package com.example.ofcapp.screens.availability

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerLayoutType
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.AppColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimepickerScreen(
    initialHour: Int,
    initialMinute: Int,
    onNavigateToSummaryScreen: () -> Unit,
    onTimeChanged: (hour: Int, minute: Int) -> Unit,
) {
    val timePickerState =
        rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true,
        )

    Column(
        modifier =
        Modifier
            .fillMaxSize().padding(bottom = DimensionsImplementation.spacing.spacingS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingM, Alignment.CenterVertically),
    ) {
        TimePickerComponent(timePickerState)
        Spacer(Modifier.weight(1f))
        PrimaryButton(
            modifier = Modifier.fillMaxWidth(),
            text = "Zur Zusammenfassung",
            onClick = {
                onTimeChanged(timePickerState.hour, timePickerState.minute)
                onNavigateToSummaryScreen()
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerComponent(timePickerState: TimePickerState) {
    val isDark = isSystemInDarkTheme()
    val accentColor = if (isDark) AppColors.PrimaryGreenDeep else AppColors.PrimaryGreenLight
    TimePicker(
        modifier = Modifier.graphicsLayer(scaleX = 0.9f, scaleY = 0.9f),
        layoutType = TimePickerLayoutType.Vertical,
        state = timePickerState,
        colors =
        TimePickerDefaults.colors(
            selectorColor = accentColor,
            timeSelectorSelectedContainerColor = accentColor,
            timeSelectorSelectedContentColor = Color.White,
            clockDialSelectedContentColor = Color.White,
            clockDialColor = if (isDark) AppColors.NeutralCharcoal else TimePickerDefaults.colors().clockDialColor,
        ),
    )
}

@Preview
@Composable
private fun TimerPickerScreenPreview() {
    TimepickerScreen(
        initialHour = 12,
        initialMinute = 0,
        onNavigateToSummaryScreen = {},
        onTimeChanged = { _, _ -> },
    )
}
