package com.example.ofcapp.screens.survey

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.example.ofcapp.components.RatingCard
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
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
    onNavigateToPollScreen: () -> Unit,
    onNavigateToSummaryScreen: () -> Unit,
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
        when (state.navigationTarget) {
            SurveyNavigationTarget.POLL_SCREEN -> {
                onNavigateToPollScreen()
                viewModel.onEvent(SurveyScreenEvent.ConsumeNavigationTarget)
            }

            SurveyNavigationTarget.SUMMARY_SCREEN -> {
                onNavigateToSummaryScreen()
                viewModel.onEvent(SurveyScreenEvent.ConsumeNavigationTarget)
            }

            null -> Unit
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
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = DimensionsImplementation.spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (!state.isCurrentUserEligibleForCurrentPoll) {
                NotAllowedToParticipateComponent()
            } else {
                SurveyComponent(
                    state = viewModel.state,
                    onSubmit = { viewModel.onEvent(SurveyScreenEvent.SubmitRatings) },
                    onRatingChanged = { playerName, newRating ->
                        viewModel.onEvent(SurveyScreenEvent.OnRatingChanged(playerName, newRating))
                    },
                )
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

    Column(Modifier.fillMaxWidth()) {
        val timerColor =
            if (state.timeLeftSeconds <= 10) Color.Red else MaterialTheme.colorScheme.onBackground
        Text(
            text = stringResource(Res.string.common_time_left_seconds, state.timeLeftSeconds),
            style = MaterialTheme.typography.headlineMedium,
            color = timerColor,
            fontWeight = FontWeight.Bold,
        )

        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
            contentPadding = PaddingValues(vertical = DimensionsImplementation.spacing.spacingS),
        ) {
            items(state.users, key = { it.name }) { user ->
                RatingCard(
                    user = user,
                    rating = state.currentRatings[user.name] ?: 0,
                    onRatingChange = { newRating -> onRatingChanged(user.name, newRating) },
                )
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
        Modifier.fillMaxWidth()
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
