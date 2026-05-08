package com.example.ofcapp.screens.clubstats.details

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.screens.clubstats.StatsCard
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.club_stats_loading
import ofcapp.composeapp.generated.resources.common_retry
import ofcapp.composeapp.generated.resources.player_detail_assists
import ofcapp.composeapp.generated.resources.player_detail_goals
import ofcapp.composeapp.generated.resources.player_detail_matches_total
import ofcapp.composeapp.generated.resources.player_detail_no_stats
import ofcapp.composeapp.generated.resources.player_detail_subtitle
import org.jetbrains.compose.resources.stringResource

@Composable
fun ClubPlayerDetailScreen(
    viewModel: PlayerDetailViewModel,
) {
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onEvent(PlayerDetailScreenEvent.ConsumeErrorMessage)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(DimensionsImplementation.spacing.spacingS),
            verticalArrangement = Arrangement.Top,
        ) {
            Text(
                text = stringResource(Res.string.player_detail_subtitle),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

            when {
                state.isLoading -> {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
                    Text(stringResource(Res.string.club_stats_loading))
                }

                state.playerStats == null -> {
                    Text(
                        text = stringResource(Res.string.player_detail_no_stats, state.playerName),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
                    PrimaryButton(
                        text = stringResource(Res.string.common_retry),
                        onClick = { viewModel.onEvent(PlayerDetailScreenEvent.Refresh) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                else -> {
                    StatsCard(
                        title = stringResource(Res.string.player_detail_matches_total),
                        value = state.playerStats.matches.toString(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        StatsCard(
                            title = stringResource(Res.string.player_detail_goals),
                            value = state.playerStats.goals.toString(),
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(DimensionsImplementation.spacing.spacingXXS))
                        StatsCard(
                            title = stringResource(Res.string.player_detail_assists),
                            value = state.playerStats.assists.toString(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter),
        )
    }
}
