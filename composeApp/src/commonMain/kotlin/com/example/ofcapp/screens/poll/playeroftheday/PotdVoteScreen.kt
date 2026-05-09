package com.example.ofcapp.screens.poll.playeroftheday

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.AppSnackbarHost
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.firebase.PotdAction
import com.example.ofcapp.firebase.PotdActionState
import com.example.ofcapp.firebase.PotdEvent
import com.example.ofcapp.firebase.PotdViewModel
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.common_time_left_seconds
import ofcapp.composeapp.generated.resources.potd_snackbar_ended
import ofcapp.composeapp.generated.resources.potd_vote_instruction
import ofcapp.composeapp.generated.resources.potd_vote_submit_button
import ofcapp.composeapp.generated.resources.potd_vote_submit_loading
import org.jetbrains.compose.resources.stringResource

@Composable
fun PotdVoteScreen(
    onNavigateToSummaryScreen: () -> Unit,
    viewModel: PotdViewModel,
) {
    val state = viewModel.state
    val isDark = isSystemInDarkTheme()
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

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier =
            Modifier
                .fillMaxSize().padding(bottom = DimensionsImplementation.spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            val timerColor = if (state.timeLeftSeconds <= 10) Color.Red else MaterialTheme.colorScheme.onBackground
            Text(
                text = stringResource(Res.string.common_time_left_seconds, state.timeLeftSeconds),
                style = AppTextStyles.headlineSmallBold(),
                color = timerColor,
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
                        color =
                        if (isSelected) {
                            AppColors.PrimaryGreen.copy(alpha = 0.12f)
                        } else if (isDark) {
                            AppColors.NeutralCharcoal
                        } else {
                            Color.White
                        },
                        border =
                        BorderStroke(
                            1.dp,
                            if (isSelected) {
                                AppColors.PrimaryGreen
                            } else if (isDark) {
                                Color.White.copy(alpha = 0.6f)
                            } else {
                                Color.LightGray.copy(alpha = 0.5f)
                            },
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
                                style = if (isSelected) AppTextStyles.bodyLargeSemiBold() else MaterialTheme.typography.bodyLarge,
                                color = if (isSelected) AppColors.PrimaryGreen else MaterialTheme.colorScheme.onSurface,
                            )

                            Box(
                                modifier =
                                Modifier
                                    .align(Alignment.CenterEnd)
                                    .size(DimensionsImplementation.spacing.spacingM)
                                    .clip(CircleShape)
                                    .background(if (isSelected) AppColors.PrimaryGreen else Color.Transparent)
                                    .border(
                                        2.dp,
                                        if (isSelected) {
                                            AppColors.PrimaryGreen
                                        } else if (isDark) {
                                            Color.White.copy(alpha = 0.6f)
                                        } else {
                                            Color.LightGray
                                        },
                                        CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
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

        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
