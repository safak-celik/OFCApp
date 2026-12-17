package com.example.clubsrating.feature.poll.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SportsScore
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.voting_closed_ended_description
import clubsrating.composeapp.generated.resources.voting_closed_ended_title
import clubsrating.composeapp.generated.resources.voting_closed_results
import clubsrating.composeapp.generated.resources.voting_closed_time_up_description
import clubsrating.composeapp.generated.resources.voting_closed_time_up_title
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.stringResource

/** Shown instead of the ballot when the poll closed before the player had sent it. */
@Composable
fun VotingClosedScreen(
    endedByHost: Boolean,
    onShowResults: () -> Unit,
    bottomInset: Dp = 0.dp,
) {
    val spacing = DimensionsImplementation.spacing
    Column(
        modifier = Modifier.fillMaxSize().padding(bottom = spacing.spacingS + bottomInset),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        Box(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = spacing.spacingS),
            contentAlignment = Alignment.Center,
        ) {
            AppStateHeader(
                title = stringResource(if (endedByHost) Res.string.voting_closed_ended_title else Res.string.voting_closed_time_up_title),
                description = stringResource(
                    if (endedByHost) Res.string.voting_closed_ended_description else Res.string.voting_closed_time_up_description,
                ),
                icon = if (endedByHost) Icons.Rounded.SportsScore else Icons.Rounded.TimerOff,
            )
        }
        PrimaryButton(
            text = stringResource(Res.string.voting_closed_results),
            onClick = onShowResults,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@ScreenPreviews
@Composable
private fun VotingClosedTimeUpPreview() {
    AppPreview { VotingClosedScreen(endedByHost = false, onShowResults = {}) }
}

@ScreenPreviews
@Composable
private fun VotingClosedByHostPreview() {
    AppPreview { VotingClosedScreen(endedByHost = true, onShowResults = {}) }
}
