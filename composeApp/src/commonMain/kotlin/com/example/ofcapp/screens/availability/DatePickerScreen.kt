package com.example.ofcapp.screens.availability

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.AppColors
import kotlin.time.Clock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerScreen(
    initialDateMillis: Long,
    onNavigateToTimePickerScreen: () -> Unit,
    onDateChanged: (Long) -> Unit,
) {
    val millisPerDay = 24L * 60L * 60L * 1000L
    val todayUtcStartMillis = remember { (Clock.System.now().toEpochMilliseconds() / millisPerDay) * millisPerDay }
    val isDark = isSystemInDarkTheme()
    val accentColor = if (isDark) AppColors.PrimaryGreenDeep else AppColors.PrimaryGreenLight
    val datePickerState =
        rememberDatePickerState(
            initialSelectedDateMillis = initialDateMillis,
            selectableDates =
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis >= todayUtcStartMillis
                }
            },
        )
    Column(
        modifier =
        Modifier
            .fillMaxSize().padding(bottom = DimensionsImplementation.spacing.spacingS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingM, Alignment.CenterVertically),
    ) {
        DatePicker(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.8f),
            title = null,
            showModeToggle = false,
            colors =
            DatePickerDefaults.colors(
                disabledSelectedDayContainerColor = Color.Transparent,
                selectedDayContentColor = Color.White,
                selectedDayContainerColor = accentColor,
                disabledSelectedDayContentColor = Color.Gray.copy(alpha = 0.45f),
                containerColor = MaterialTheme.colorScheme.surface,
                todayDateBorderColor = accentColor,
                todayContentColor = MaterialTheme.colorScheme.onSurface,
            ),
            state = datePickerState,
        )
        Spacer(Modifier.weight(1f))
        PrimaryButton(
            modifier = Modifier.fillMaxWidth(),
            text = "Weiter",
            enabled = datePickerState.selectedDateMillis != null,
            onClick = {
                val selectedMillis = datePickerState.selectedDateMillis ?: todayUtcStartMillis
                onDateChanged(selectedMillis)
                onNavigateToTimePickerScreen()
            },
        )
    }
}

@Preview
@Composable
private fun DatePickerScreenPreview() {
    val millisPerDay = 24L * 60L * 60L * 1000L
    val todayUtcStartMillis = Clock.System.now().toEpochMilliseconds() / millisPerDay * millisPerDay
    DatePickerScreen(
        initialDateMillis = todayUtcStartMillis,
        onNavigateToTimePickerScreen = {},
        onDateChanged = {},
    )
}
