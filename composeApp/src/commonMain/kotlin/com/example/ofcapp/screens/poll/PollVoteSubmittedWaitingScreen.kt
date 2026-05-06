package com.example.ofcapp.screens.poll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.ofcapp.dimensions.DimensionsImplementation
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.poll_submit_success_desc
import ofcapp.composeapp.generated.resources.poll_submit_success_title
import ofcapp.composeapp.generated.resources.poll_submit_wait_desc
import org.jetbrains.compose.resources.stringResource

@Composable
fun PollVoteSubmittedWaitingScreen() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            stringResource(Res.string.poll_submit_success_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
        Text(
            stringResource(Res.string.poll_submit_success_desc),
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(Res.string.poll_submit_wait_desc),
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingM))
    }
}
