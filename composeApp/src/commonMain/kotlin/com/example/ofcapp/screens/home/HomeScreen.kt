package com.example.ofcapp.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ofcapp.components.StatsCard
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PollEvent
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.firebase.PotdViewModel
import com.example.ofcapp.screens.summary.components.PollAverageLineChart
import com.example.ofcapp.utils.AppColors.SoftGreen
import com.example.ofcapp.utils.AppTextStyles
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.home_join_poll
import ofcapp.composeapp.generated.resources.home_join_potd
import ofcapp.composeapp.generated.resources.home_last_performance
import ofcapp.composeapp.generated.resources.home_start_poll
import ofcapp.composeapp.generated.resources.home_start_potd
import ofcapp.composeapp.generated.resources.login_host_password_overview
import ofcapp.composeapp.generated.resources.player_detail_assists
import ofcapp.composeapp.generated.resources.player_detail_goals
import org.jetbrains.compose.resources.stringResource

@Composable
fun HomeScreen(
    onNavigateToPoll: () -> Unit,
    onNavigateToPotd: () -> Unit,
    onNavigatePollVoteSubmittedWaiting: () -> Unit,
    onNavigateToHostPasswordOverview: () -> Unit,
    pollViewModel: PollViewModel,
    potdViewModel: PotdViewModel,
    viewModel: HomeViewModel,
) {
    val pollState = pollViewModel.state
    val potdState = potdViewModel.state
    val state = viewModel.state

    LaunchedEffect(pollState.currentPollId, pollState.votingStatus.isVotingActive) {
        pollViewModel.onEvent(PollEvent.RefreshVoteStatus)
    }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            viewModel.onEvent(HomeScreenEvent.ConsumeErrorMessage)
        }
    }

    if (state.isLoading && state.chartEntries.isEmpty() && state.playerStats == null) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            CircularProgressIndicator(color = SoftGreen)
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS, Alignment.Top),
    ) {
        if (state.chartEntries.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.home_last_performance),
                style = AppTextStyles.bodyLargeBold(),
                modifier = Modifier.fillMaxWidth(),
            )
            PollAverageLineChart(
                entries = state.chartEntries,
                titleAndSelectorsAreVisible = false,
            )
        }

        if (state.playerStats != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
            ) {
                StatsCard(
                    title = stringResource(Res.string.player_detail_goals),
                    value = state.playerStats.goals.toString(),
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    icon = { Text("⚽", fontSize = 18.sp) },
                )
                StatsCard(
                    title = stringResource(Res.string.player_detail_assists),
                    value = state.playerStats.assists.toString(),
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Handshake, // Dein Vector-Icon
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary, // Optional: Icon in deiner App-Farbe einfärben
                            modifier = Modifier.size(20.dp),
                        )
                    },
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        if (pollState.isCurrentUserHost ) {
            SecondaryButton(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(Res.string.login_host_password_overview),
                onClick = onNavigateToHostPasswordOverview,
            )
        }
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacing3XS))
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = DimensionsImplementation.spacing.spacingS),
            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
        ) {
            PrimaryButton(
                text =
                if (pollState.isCurrentUserHost && !pollState.votingStatus.isVotingActive) {
                    stringResource(Res.string.home_start_poll)
                } else {
                    stringResource(Res.string.home_join_poll)
                },
                onClick = {
                    if (pollState.votingStatus.isVotingActive && pollState.votingStatus.hasUserVoted) {
                        onNavigatePollVoteSubmittedWaiting()
                    } else {
                        onNavigateToPoll()
                    }
                },
                enabled = pollState.isCurrentUserHost || pollState.votingStatus.isVotingActive,
                modifier = Modifier.weight(1f),
            )
            PrimaryButton(
                text =
                if (potdState.isCurrentUserHost && !potdState.isVotingActive) {
                    stringResource(Res.string.home_start_potd)
                } else {
                    stringResource(Res.string.home_join_potd)
                },
                onClick = onNavigateToPotd,
                enabled = potdState.isCurrentUserHost || potdState.isVotingActive,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
