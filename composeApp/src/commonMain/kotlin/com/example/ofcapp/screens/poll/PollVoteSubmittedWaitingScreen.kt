package com.example.ofcapp.screens.poll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.poll_submit_success_title
import ofcapp.composeapp.generated.resources.poll_submit_wait_button_cancel_voting
import ofcapp.composeapp.generated.resources.poll_submit_wait_desc
import org.jetbrains.compose.resources.stringResource

@Composable
fun PollVoteSubmittedWaitingScreen(
    time: Int,
    isHostUser: Boolean,
    onCancelVoting: () -> Unit,
    onNavigationToSummaryClick: () -> Unit,
) {
    LaunchedEffect(time) {
        if (time <= 0) {
            onNavigationToSummaryClick()
        }
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = DimensionsImplementation.spacing.spacingS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        Text(
            text = stringResource(Res.string.poll_submit_success_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
        Text(
            text = stringResource(Res.string.poll_submit_wait_desc, time),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.weight(1f))
        PrimaryButton(
            modifier = Modifier.fillMaxWidth(),
            text = "Umfrageergebnisse einsehen",
            onClick = { onNavigationToSummaryClick() },
        )
        if (isHostUser) {
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
            SecondaryButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.poll_submit_wait_button_cancel_voting),
                onClick = { onCancelVoting() },
            )
        }
    }
}
