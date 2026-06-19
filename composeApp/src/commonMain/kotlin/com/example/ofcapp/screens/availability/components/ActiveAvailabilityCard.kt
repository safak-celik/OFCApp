package com.example.ofcapp.screens.availability.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.screens.availability.formatScheduledTimeForDisplay
import com.example.ofcapp.utils.AppTextStyles
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.availability_join
import ofcapp.composeapp.generated.resources.availability_submit_no
import ofcapp.composeapp.generated.resources.availability_submit_vote
import ofcapp.composeapp.generated.resources.availability_submit_yes
import org.jetbrains.compose.resources.stringResource

@Composable
fun ActiveAvailabilityCard(
    scheduledTimeLabel: String,
    notificationBody: String,
    currentVote: Boolean?,
    hasUserVoted: Boolean,
    onSubmitStarted: () -> Unit,
    onVoteYes: () -> Unit,
    onVoteNo: () -> Unit,
    isVoteLoading: Boolean,
) {
    var selectedVote by remember(currentVote) { mutableStateOf(currentVote) }
    val displayScheduledTimeLabel = remember(scheduledTimeLabel) { formatScheduledTimeForDisplay(scheduledTimeLabel) }

    val isUiLocked = hasUserVoted || isVoteLoading

    Surface(
        modifier = Modifier.fillMaxWidth().padding(top = DimensionsImplementation.spacing.spacingXS)
            .border(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape = RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingS),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = DimensionsImplementation.spacing.spacing4XS,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(DimensionsImplementation.spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
        ) {
            Text(
                text = notificationBody.trim().ifBlank { stringResource(Res.string.availability_join) },
                style = AppTextStyles.titleMediumBold(),
            )
            Text(
                text = displayScheduledTimeLabel,
                style = AppTextStyles.bodyMediumSemiBold(),
            )
            Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                ButtonSelection(
                    text = stringResource(Res.string.availability_submit_yes),
                    isSelected = selectedVote == true,
                    onSelected = {
                        if (!isUiLocked) selectedVote = true
                    },
                )
                ButtonSelection(
                    text = stringResource(Res.string.availability_submit_no),
                    isSelected = selectedVote == false,
                    onSelected = {
                        if (!isUiLocked) selectedVote = false
                    },
                )
            }
            Spacer(Modifier.height(DimensionsImplementation.spacing.spacingS))
            PrimaryButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.availability_submit_vote),
                onClick = {
                    if (isUiLocked) return@PrimaryButton
                    val vote = selectedVote ?: return@PrimaryButton
                    onSubmitStarted()
                    if (vote) onVoteYes() else onVoteNo()
                },
                enabled = !isUiLocked && selectedVote != null,
            )
        }
    }
}

@Preview
@Composable
private fun ActiveAvailabilityCardPreView() {
    ActiveAvailabilityCard(
        scheduledTimeLabel = "Heute 20:00 Uhr",
        notificationBody = "",
        currentVote = null,
        hasUserVoted = false,
        onSubmitStarted = {},
        onVoteYes = {},
        onVoteNo = {},
        isVoteLoading = false,
    )
}
