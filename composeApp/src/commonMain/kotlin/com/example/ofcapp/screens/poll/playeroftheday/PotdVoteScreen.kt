package com.example.ofcapp.screens.poll.playeroftheday

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PotdAction
import com.example.ofcapp.firebase.PotdActionState
import com.example.ofcapp.firebase.PotdEvent
import com.example.ofcapp.firebase.PotdViewModel
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.common_time_left_seconds
import ofcapp.composeapp.generated.resources.poll_end_action
import ofcapp.composeapp.generated.resources.potd_snackbar_ended
import ofcapp.composeapp.generated.resources.potd_title
import ofcapp.composeapp.generated.resources.potd_vote_instruction
import ofcapp.composeapp.generated.resources.potd_vote_submit_button
import ofcapp.composeapp.generated.resources.potd_vote_submit_loading
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PotdVoteScreen(
    onBack: () -> Unit,
    onNavigateToSummaryScreen: () -> Unit,
    viewModel: PotdViewModel,
) {
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }
    val endedMessage = stringResource(Res.string.potd_snackbar_ended)

    val isSubmitLoading =
        state.actionState is PotdActionState.Loading &&
            state.actionState.action == PotdAction.SUBMIT_VOTE
    val isEndLoading =
        state.actionState is PotdActionState.Loading &&
            state.actionState.action == PotdAction.END_POTD

    LaunchedEffect(state.actionState) {
        when (val actionState = state.actionState) {
            is PotdActionState.Success -> {
                when (actionState.action) {
                    PotdAction.SUBMIT_VOTE -> {
                        viewModel.onEvent(PotdEvent.ConsumeActionState)
                    }

                    PotdAction.END_POTD -> {
                        snackbarHostState.showSnackbar(endedMessage)
                        viewModel.onEvent(PotdEvent.ConsumeActionState)
                    }

                    else -> Unit
                }
            }

            is PotdActionState.Failure -> {
                when (actionState.action) {
                    PotdAction.SUBMIT_VOTE,
                    PotdAction.END_POTD,
                    -> {
                        snackbarHostState.showSnackbar(actionState.message)
                        viewModel.onEvent(PotdEvent.ConsumeActionState)
                    }

                    else -> Unit
                }
            }

            else -> Unit
        }
    }

    LaunchedEffect(state.isVotingActive, state.hasUserVoted) {
        if (!state.isVotingActive || state.hasUserVoted) {
            onNavigateToSummaryScreen()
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
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(
                    vertical = DimensionsImplementation.spacing.spacingM,
                    horizontal = DimensionsImplementation.spacing.spacingS,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val timerColor = if (state.timeLeftSeconds <= 10) Color.Red else MaterialTheme.colorScheme.onBackground
            Text(
                text = stringResource(Res.string.common_time_left_seconds, state.timeLeftSeconds),
                style = MaterialTheme.typography.headlineSmall,
                color = timerColor,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
            Text(
                text = stringResource(Res.string.potd_vote_instruction),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = DimensionsImplementation.spacing.spacingXXS),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
            ) {
                items(state.voteCandidates, key = { it }) { candidate ->
                    val isSelected = state.selectedCandidate == candidate
                    Surface(
                        modifier =
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(DimensionsImplementation.spacing.spacingXS))
                            .clickable { viewModel.onEvent(PotdEvent.SelectCandidate(candidate)) },
                        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingXS),
                        color = if (isSelected) Color(0xFF66BB6A).copy(alpha = 0.12f) else Color.White,
                        border =
                        BorderStroke(
                            1.dp,
                            if (isSelected) Color(0xFF66BB6A) else Color.LightGray.copy(alpha = 0.5f),
                        ),
                    ) {
                        Box(
                            modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(DimensionsImplementation.spacing.spacingXS),
                        ) {
                            Text(
                                text = candidate,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            )

                            Box(
                                modifier =
                                Modifier
                                    .align(Alignment.CenterEnd)
                                    .size(DimensionsImplementation.spacing.spacingM)
                                    .clip(CircleShape)
                                    .background(if (isSelected) Color(0xFF66BB6A) else Color.Transparent)
                                    .border(2.dp, if (isSelected) Color(0xFF66BB6A) else Color.LightGray, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(DimensionsImplementation.spacing.spacingXS),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isSubmitLoading) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
            }

            PrimaryButton(
                text =
                if (isSubmitLoading) {
                    stringResource(Res.string.potd_vote_submit_loading)
                } else {
                    stringResource(Res.string.potd_vote_submit_button)
                },
                onClick = { viewModel.onEvent(PotdEvent.SubmitVote) },
                enabled = !isSubmitLoading && !isEndLoading && state.canSubmitVote,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
