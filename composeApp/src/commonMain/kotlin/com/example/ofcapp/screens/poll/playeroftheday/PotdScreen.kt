package com.example.ofcapp.screens.poll.playeroftheday

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PotdAction
import com.example.ofcapp.firebase.PotdActionState
import com.example.ofcapp.firebase.PotdEvent
import com.example.ofcapp.firebase.PotdViewModel
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.common_loading_check_host
import ofcapp.composeapp.generated.resources.common_loading_check_vote_status
import ofcapp.composeapp.generated.resources.common_time_left_seconds
import ofcapp.composeapp.generated.resources.poll_end_action
import ofcapp.composeapp.generated.resources.poll_host_mode_active
import ofcapp.composeapp.generated.resources.potd_end_loading
import ofcapp.composeapp.generated.resources.potd_end_now
import ofcapp.composeapp.generated.resources.potd_not_eligible
import ofcapp.composeapp.generated.resources.potd_participants_selected_count
import ofcapp.composeapp.generated.resources.potd_running_title
import ofcapp.composeapp.generated.resources.potd_select_start_button
import ofcapp.composeapp.generated.resources.potd_snackbar_ended
import ofcapp.composeapp.generated.resources.potd_snackbar_saved
import ofcapp.composeapp.generated.resources.potd_start_desc
import ofcapp.composeapp.generated.resources.potd_thanks_voted
import ofcapp.composeapp.generated.resources.potd_title
import ofcapp.composeapp.generated.resources.potd_wait_desc
import ofcapp.composeapp.generated.resources.potd_wait_host
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PotdScreen(
    onBack: () -> Unit,
    onNavigateToParticipantSelection: () -> Unit,
    onNavigateToVoteScreen: () -> Unit,
    viewModel: PotdViewModel,
) {
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }
    val voteSavedMessage = stringResource(Res.string.potd_snackbar_saved)
    val endedMessage = stringResource(Res.string.potd_snackbar_ended)

    val isEndLoading =
        state.actionState is PotdActionState.Loading &&
                state.actionState.action == PotdAction.END_POTD

    LaunchedEffect(state.actionState) {
        when (val actionState = state.actionState) {
            is PotdActionState.Success -> {
                when (actionState.action) {
                    PotdAction.SUBMIT_VOTE -> snackbarHostState.showSnackbar(voteSavedMessage)
                    PotdAction.END_POTD -> snackbarHostState.showSnackbar(endedMessage)
                    else -> Unit
                }
                viewModel.onEvent(PotdEvent.ConsumeActionState)
            }

            is PotdActionState.Failure -> {
                snackbarHostState.showSnackbar(actionState.message)
                viewModel.onEvent(PotdEvent.ConsumeActionState)
            }

            else -> Unit
        }
    }

    LaunchedEffect(
        state.isVotingActive,
        state.isVoteStatusResolved,
        state.hasUserVoted,
        state.isCurrentUserSelectedParticipant,
    ) {
        if (
            state.isVotingActive &&
            state.isVoteStatusResolved &&
            !state.hasUserVoted &&
            state.isCurrentUserSelectedParticipant
        ) {
            onNavigateToVoteScreen()
        }
    }

    Scaffold(
        containerColor = Color.White,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.White,
                    ),
                title = { Text(stringResource(Res.string.potd_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    if (state.isCurrentUserHost && state.isVotingActive) {
                        TextButton(
                            onClick = { viewModel.onEvent(PotdEvent.EndPotdAsHost) },
                            enabled = !isEndLoading,
                        ) {
                            Text(stringResource(Res.string.poll_end_action))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(DimensionsImplementation.spacing.spacingS),
            shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
            color = Color.White,
            shadowElevation = DimensionsImplementation.spacing.spacing3XS,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(DimensionsImplementation.spacing.spacingS),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingM, Alignment.Top),
            ) {
                when {
                    !state.isHostStatusResolved -> {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                        Text(stringResource(Res.string.common_loading_check_host))
                    }

                    !state.isVotingActive && state.isCurrentUserHost -> {
                        Text(stringResource(Res.string.poll_host_mode_active), style = MaterialTheme.typography.headlineLarge)
                        Text(
                            text = stringResource(Res.string.potd_start_desc),
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text =
                                stringResource(
                                    Res.string.potd_participants_selected_count,
                                    state.selectedParticipants.size,
                                    state.availableParticipants.size,
                                ),
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.weight(1f))
                        PrimaryButton(
                            text = stringResource(Res.string.potd_select_start_button),
                            onClick = onNavigateToParticipantSelection,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    state.hasUserVoted -> {
                        Text(
                            text = stringResource(Res.string.potd_thanks_voted),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        Text(stringResource(Res.string.common_time_left_seconds, state.timeLeftSeconds))
                    }

                    state.isVotingActive && state.isCurrentUserHost -> {
                        Text(
                            text = stringResource(Res.string.potd_running_title),
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                        Text(stringResource(Res.string.common_time_left_seconds, state.timeLeftSeconds))
                        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))
                        PrimaryButton(
                            text =
                                if (isEndLoading) {
                                    stringResource(Res.string.potd_end_loading)
                                } else {
                                    stringResource(Res.string.potd_end_now)
                                },
                            onClick = { viewModel.onEvent(PotdEvent.EndPotdAsHost) },
                            enabled = !isEndLoading,
                        )
                    }

                    !state.isVotingActive -> {
                        Text(
                            text = stringResource(Res.string.potd_wait_host),
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                        Text(
                            stringResource(Res.string.potd_wait_desc),
                            textAlign = TextAlign.Center,
                        )
                    }

                    !state.isVoteStatusResolved -> {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                        Text(stringResource(Res.string.common_loading_check_vote_status))
                    }

                    !state.isCurrentUserSelectedParticipant -> {
                        Text(
                            stringResource(Res.string.potd_not_eligible),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}
