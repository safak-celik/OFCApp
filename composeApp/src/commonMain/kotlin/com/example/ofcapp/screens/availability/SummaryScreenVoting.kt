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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.summary_screen_voting_availability_title
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SummaryScreenVoting(
    selectedDateMillis: Long,
    selectedHour: Int,
    selectedMinute: Int,
    isStartLoading: Boolean,
    onStartAvailability: () -> Unit,
    onStarted: () -> Unit,
    onBack: () -> Unit,
    actionState: AvailabilityActionState,
    onConsumeActionState: () -> Unit,
) {
    val summaryLabel =
        remember(selectedDateMillis, selectedHour, selectedMinute) {
            formatSummaryLabel(selectedDateMillis, selectedHour, selectedMinute)
        }

    LaunchedEffect(actionState) {
        if (actionState is AvailabilityActionState.Success && actionState.action == AvailabilityAction.START_AVAILABILITY) {
            onConsumeActionState()
            onStarted()
        }
    }

    Scaffold(
        containerColor = Color.White,
        topBar = {
            CenterAlignedTopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
                title = { Text(stringResource(Res.string.summary_screen_voting_availability_title)) },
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
                    .padding(DimensionsImplementation.spacing.spacingM),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingM, Alignment.CenterVertically),
            ) {
                Text(
                    text = "Vereinbare für folgenden Zeitpunkt eine Umfrage",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = summaryLabel,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.weight(1f))

                PrimaryButton(
                    modifier = Modifier.fillMaxWidth(),
                    text = "Umfrage starten",
                    onClick = onStartAvailability,
                    enabled = !isStartLoading,
                )
            }
        }
    }
}

private fun formatSummaryLabel(
    dateMillis: Long,
    hour: Int,
    minute: Int,
): String {
    val date = Instant.fromEpochMilliseconds(dateMillis).toLocalDateTime(TimeZone.currentSystemDefault()).date
    val day = date.day.toString().padStart(2, '0')
    val month = date.month.number.toString().padStart(2, '0')
    val year = date.year
    val hourLabel = hour.toString().padStart(2, '0')
    val minuteLabel = minute.toString().padStart(2, '0')

    val today = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    val tomorrow = today.plus(DatePeriod(days = 1))

    return when (date) {
        today -> "Heute um $hourLabel:$minuteLabel Uhr"
        tomorrow -> "Morgen um $hourLabel:$minuteLabel Uhr"
        else -> "$day.$month.$year um $hourLabel:$minuteLabel Uhr"
    }
}

@Preview
@Composable
private fun SummaryScreenVotingPreview() {
    SummaryScreenVoting(
        selectedDateMillis = 0L,
        selectedHour = 20,
        selectedMinute = 30,
        isStartLoading = false,
        onStartAvailability = {},
        onStarted = {},
        actionState = AvailabilityActionState.Idle,
        onConsumeActionState = {},
        onBack = {},
    )
}
