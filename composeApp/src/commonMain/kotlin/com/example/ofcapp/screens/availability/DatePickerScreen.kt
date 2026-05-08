package com.example.ofcapp.screens.availability

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.date_picker_screen_title
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerScreen(
    initialDateMillis: Long,
    onBack: () -> Unit,
    onNavigateToTimePickerScreen: () -> Unit,
    onDateChanged: (Long) -> Unit,
) {
    val millisPerDay = 24L * 60L * 60L * 1000L
    val todayUtcStartMillis = remember { (Clock.System.now().toEpochMilliseconds() / millisPerDay) * millisPerDay }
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
    Scaffold(
        containerColor = Color.White,
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
                title = { Text(stringResource(Res.string.date_picker_screen_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { padding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(DimensionsImplementation.spacing.spacingS),
            shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
            color = Color.White,
            shadowElevation = DimensionsImplementation.spacing.spacing3XS,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = DimensionsImplementation.spacing.spacingS),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingM, Alignment.CenterVertically),
            ) {
                DatePicker(
                    modifier = Modifier.fillMaxWidth().fillMaxHeight(0.8f),
                    title = null,
                    showModeToggle = false,
                    colors = DatePickerDefaults.colors(
                        disabledSelectedDayContainerColor = Color.Transparent,
                        selectedDayContentColor = Color.White,
                        selectedDayContainerColor = Color(0xFF81C784),
                        disabledSelectedDayContentColor = Color.Gray.copy(alpha = 0.45f),
                        containerColor = Color.White,
                        todayDateBorderColor = Color(0xFF81C784),
                        todayContentColor = Color.Black,

                        ),
                    state = datePickerState,
                )
                Spacer(Modifier.weight(1f))
                PrimaryButton(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = DimensionsImplementation.spacing.spacingM),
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
        onBack = {},
    )
}
