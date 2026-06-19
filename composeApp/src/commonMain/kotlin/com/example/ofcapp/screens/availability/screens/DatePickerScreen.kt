package com.example.ofcapp.screens.availability.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.isIos
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.isAppInDarkTheme
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.availability_date_next_button
import ofcapp.composeapp.generated.resources.availability_date_picker_title
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerScreen(
    initialDateMillis: Long,
    onNavigateToTimePickerScreen: () -> Unit,
    onDateChanged: (Long) -> Unit,
) {
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current
    val millisPerDay = 24L * 60L * 60L * 1000L
    val todayUtcStartMillis = remember { (Clock.System.now().toEpochMilliseconds() / millisPerDay) * millisPerDay }
    val isDark = isAppInDarkTheme()
    val accentColor = if (isDark) AppColors.PrimaryGreenDeep else AppColors.PrimaryGreenLight
    val datePickerState =
        rememberDatePickerState(
            initialSelectedDateMillis = initialDateMillis,
            selectableDates =
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= todayUtcStartMillis
            },
        )
    Column(
        modifier = Modifier.fillMaxSize().padding(
            top = DimensionsImplementation.spacing.spacingS,
            bottom =
            DimensionsImplementation.spacing.spacingS + floatingBottomBarInset,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingM, Alignment.CenterVertically),
    ) {
        DatePicker(
            headline = {
                Text(
                    modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS),
                    text = stringResource(Res.string.availability_date_picker_title),
                    style = AppTextStyles.titleLargeBold(),
                )
            },
            title = null,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isIos()) Modifier.fillMaxHeight(0.8f) else Modifier.wrapContentHeight())
                .clip(RoundedCornerShape(16.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp)),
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
            text = stringResource(Res.string.availability_date_next_button),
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
    Surface(modifier = Modifier.padding(DimensionsImplementation.spacing.spacingS)) {
        DatePickerScreen(
            initialDateMillis = todayUtcStartMillis,
            onNavigateToTimePickerScreen = {},
            onDateChanged = {},
        )
    }
}
