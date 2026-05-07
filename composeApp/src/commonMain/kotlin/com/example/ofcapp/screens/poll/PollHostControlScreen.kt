package com.example.ofcapp.screens.poll

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.poll_host_description
import ofcapp.composeapp.generated.resources.poll_host_mode_active
import ofcapp.composeapp.generated.resources.poll_open_participant_selection
import ofcapp.composeapp.generated.resources.poll_reset_button
import ofcapp.composeapp.generated.resources.poll_reset_loading
import org.jetbrains.compose.resources.stringResource

@Composable
fun PollHostControlScreen(
    isResetLoading: Boolean,
    onOpenParticipantSelection: () -> Unit,
    onResetRatings: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(Res.string.poll_host_mode_active), style = MaterialTheme.typography.headlineLarge)
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
        Text(
            stringResource(Res.string.poll_host_description),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.weight(weight = 1f))
        PrimaryButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.poll_open_participant_selection),
            onClick = onOpenParticipantSelection,
        )
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

        /**
         * TODO for now disabled //!isResetLoading,
         */
        PrimaryButton(
            modifier = Modifier.fillMaxWidth(),
            text =
                if (isResetLoading) {
                    stringResource(Res.string.poll_reset_loading)
                } else {
                    stringResource(Res.string.poll_reset_button)
                },
            enabled = false,
            onClick = onResetRatings,
        )
    }
}
