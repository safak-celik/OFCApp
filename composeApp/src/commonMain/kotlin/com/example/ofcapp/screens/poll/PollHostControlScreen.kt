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
import androidx.compose.ui.text.style.TextAlign
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.poll_host_mode_active
import ofcapp.composeapp.generated.resources.poll_open_participant_selection
import ofcapp.composeapp.generated.resources.poll_reset_button
import ofcapp.composeapp.generated.resources.poll_reset_loading
import ofcapp.composeapp.generated.resources.poll_selected_count
import ofcapp.composeapp.generated.resources.poll_wait_host_desc
import ofcapp.composeapp.generated.resources.poll_wait_host_title
import org.jetbrains.compose.resources.stringResource

@Composable
fun PollHostControlScreen(
    selectedParticipantsCount: Int,
    totalParticipantsCount: Int,
    isResetLoading: Boolean,
    onOpenParticipantSelection: () -> Unit,
    onResetRatings: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(Res.string.poll_wait_host_title), style = MaterialTheme.typography.headlineLarge)
        Text(
            stringResource(Res.string.poll_wait_host_desc),
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingM))
        Text(stringResource(Res.string.poll_host_mode_active), style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))

        PrimaryButton(
            modifier = Modifier.fillMaxWidth(),
            text = stringResource(Res.string.poll_open_participant_selection),
            onClick = onOpenParticipantSelection,
        )

        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
        Text(
            text =
            stringResource(
                Res.string.poll_selected_count,
                selectedParticipantsCount,
                totalParticipantsCount,
            ),
            style = MaterialTheme.typography.bodyMedium,
        )

        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))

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
