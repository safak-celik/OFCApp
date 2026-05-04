package com.example.ofcapp.screens.poll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.poll_submit_success_desc
import ofcapp.composeapp.generated.resources.poll_submit_success_title
import ofcapp.composeapp.generated.resources.poll_submit_wait_desc
import ofcapp.composeapp.generated.resources.poll_view_results
import org.jetbrains.compose.resources.stringResource

@Composable
fun PollVoteSubmittedWaitingScreen(
    onNavigateToSummaryScreen: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            stringResource(Res.string.poll_submit_success_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
        Text(stringResource(Res.string.poll_submit_success_desc))
        Text(stringResource(Res.string.poll_submit_wait_desc))
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingM))
        PrimaryButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.poll_view_results),
            onClick = onNavigateToSummaryScreen
        )
    }
}

