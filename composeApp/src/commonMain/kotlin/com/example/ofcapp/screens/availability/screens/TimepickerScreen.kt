package com.example.ofcapp.screens.availability.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerLayoutType
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.isAppInDarkTheme
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.availability_time_summary_button
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimepickerScreen(
    initialHour: Int,
    initialMinute: Int,
    onNavigateToSummaryScreen: () -> Unit,
    onTimeChanged: (hour: Int, minute: Int) -> Unit,
) {
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current
    val timePickerState =
        rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true,
        )

    Column(
        modifier =
        Modifier
            .fillMaxSize().padding(
                top = DimensionsImplementation.spacing.spacingS,
                bottom =
                DimensionsImplementation.spacing.spacingS + floatingBottomBarInset,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingM, Alignment.CenterVertically),
    ) {
        TimePickerComponent(timePickerState)
        Spacer(Modifier.weight(1f))
        PrimaryButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.availability_time_summary_button),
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
    val isDark = isAppInDarkTheme()
    val accentColor = if (isDark) AppColors.PrimaryGreenDeep else AppColors.PrimaryGreenLight
    Box(
        Modifier
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
    ) {
        TimePicker(
            modifier = Modifier.padding(DimensionsImplementation.spacing.spacingM),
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
