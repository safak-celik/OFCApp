package com.example.ofcapp.screens.availability

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerLayoutType
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.tooling.preview.Preview
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.timepicker_screen_title
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimepickerScreen(
    initialHour: Int,
    initialMinute: Int,
    onBack: () -> Unit,
    onNavigateToSummaryScreen: () -> Unit,
    onTimeChanged: (hour: Int, minute: Int) -> Unit,
) {
    val timePickerState =
        rememberTimePickerState(
            initialHour = initialHour,
            initialMinute = initialMinute,
            is24Hour = true,
        )

    Scaffold(
        containerColor = Color.White,
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
                title = { Text(stringResource(Res.string.timepicker_screen_title)) },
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
                    .fillMaxSize()
                    .padding(DimensionsImplementation.spacing.spacingS),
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
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerComponent(timePickerState: TimePickerState) {
    TimePicker(
        modifier = Modifier.graphicsLayer(scaleX = 0.9f, scaleY = 0.9f),
        layoutType = TimePickerLayoutType.Vertical,
        state = timePickerState,
        colors =
            TimePickerDefaults.colors(
                selectorColor = Color(0xFF81C784),
                timeSelectorSelectedContainerColor = Color(0xFF81C784),
                timeSelectorSelectedContentColor = Color.White,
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
        onBack = { },
    )
}
