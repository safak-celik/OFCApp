package com.example.ofcapp.screens.poll

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.poll_end_now
import ofcapp.composeapp.generated.resources.poll_host_running
import org.jetbrains.compose.resources.stringResource

@Composable
fun PollHostRunningScreen(
    timeLeftSeconds: Int,
    isEndLoading: Boolean,
    onEndPoll: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(Res.string.poll_host_running, timeLeftSeconds),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

        if (isEndLoading) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
        }

        PrimaryButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.poll_end_now),
            enabled = !isEndLoading,
            onClick = onEndPoll
        )
    }
}

