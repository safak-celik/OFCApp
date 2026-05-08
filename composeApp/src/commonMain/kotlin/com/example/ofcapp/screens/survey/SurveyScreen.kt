package com.example.ofcapp.screens.survey

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.components.RatingCard
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.isDesktop
import com.example.ofcapp.user.User
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.common_time_left_seconds
import ofcapp.composeapp.generated.resources.poll_end_action
import ofcapp.composeapp.generated.resources.poll_not_eligible_desc
import ofcapp.composeapp.generated.resources.poll_not_eligible_title
import ofcapp.composeapp.generated.resources.poll_title
import ofcapp.composeapp.generated.resources.survey_submit_button
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurveyScreen(
    onBack: () -> Unit,
    onSubmitVoting: () -> Unit,
    viewModel: SurveyScreenViewModel,
) {
    val state = viewModel.state
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onEvent(SurveyScreenEvent.ConsumeSnackbarMessage)
        }
    }

    LaunchedEffect(state.navigationTarget) {
        if (state.navigationTarget != null) {
            onSubmitVoting()
            viewModel.onEvent(SurveyScreenEvent.ConsumeNavigationTarget)
        }
    }

    Scaffold(
        containerColor = Color.White,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.poll_title)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    if (state.isCurrentUserHost && state.isVotingActive) {
                        TextButton(
                            onClick = { viewModel.onEvent(SurveyScreenEvent.EndPollAsHost) },
                            enabled = !state.isEndLoading,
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
                .padding(
                    vertical = DimensionsImplementation.spacing.spacingS,
                    horizontal = DimensionsImplementation.spacing.spacingXS
                ),
            shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingM),
            color = Color.White,
            shadowElevation = DimensionsImplementation.spacing.spacing3XS,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(DimensionsImplementation.spacing.spacingXS),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS, Alignment.Top),
            ) {
                if (!state.isCurrentUserEligibleForCurrentPoll) {
                    NotAllowedToParticipateComponent()
                } else {
                    SurveyComponent(
                        state = viewModel.state,
                        onSubmit = {
                            viewModel.onEvent(SurveyScreenEvent.SubmitRatings)
                        },
                        onRatingChanged = { playerName, newRating ->
                            viewModel.onEvent(SurveyScreenEvent.OnRatingChanged(playerName, newRating))
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SurveyComponent(
    state: SurveyScreenViewState,
    onRatingChanged: (String, Int) -> Unit,
    onSubmit: () -> Unit,
) {
    val isDesktopTarget = remember { isDesktop() }

    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val timerColor =
            if (state.timeLeftSeconds <= 10) Color.Red else MaterialTheme.colorScheme.onBackground
        Text(
            text = stringResource(Res.string.common_time_left_seconds, state.timeLeftSeconds),
            style = MaterialTheme.typography.headlineMedium,
            color = timerColor,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
        )

        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val useTwoColumns = isDesktopTarget && maxWidth >= 560.dp && state.users.size > 1

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
                contentPadding = PaddingValues(vertical = DimensionsImplementation.spacing.spacingS),
            ) {
                if (useTwoColumns) {
                    val rows = state.users.chunked(2)
                    items(rows, key = { row -> row.joinToString("|") { it.name } }) { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
                        ) {
                            row.forEach { user ->
                                Box(modifier = Modifier.weight(1f)) {
                                    RatingCard(
                                        user = user,
                                        rating = state.currentRatings[user.name] ?: 0,
                                        onRatingChange = { newRating -> onRatingChanged(user.name, newRating) },
                                    )
                                }
                            }

                            if (row.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    items(state.users, key = { it.name }) { user ->
                        RatingCard(
                            user = user,
                            rating = state.currentRatings[user.name] ?: 0,
                            onRatingChange = { newRating -> onRatingChanged(user.name, newRating) },
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

        if (state.isSubmitLoading) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
        }
        PrimaryButton(
            onClick = { onSubmit() },
            enabled = state.canSubmit,
            text = stringResource(Res.string.survey_submit_button),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun NotAllowedToParticipateComponent() {
    Column(
        Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(Res.string.poll_not_eligible_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))

        Text(
            text = stringResource(Res.string.poll_not_eligible_desc),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
        )
    }
}

@Preview
@Composable
private fun SurveyComponentPreview() {
    Surface {
        val state =
            SurveyScreenViewState
                .empty(
                    users =
                        listOf(
                            User(hostUser = true, name = "Hawk354", rating = 0),
                            User(hostUser = false, name = "Devynonfire", rating = 0),
                        ),
                ).copy(
                    currentRatings = mapOf("Hawk354" to 7, "Devynonfire" to 9),
                    isVotingActive = true,
                    timeLeftSeconds = 38,
                    isVoteStatusResolved = true,
                )
        SurveyComponent(
            state = state,
            onRatingChanged = { _, _ -> },
            onSubmit = {},
        )
    }
}

@Preview
@Composable
private fun NotAllowedToParticipateComponentPreview() {
    Surface {
        NotAllowedToParticipateComponent()
    }
}
