package com.example.ofcapp.presentation.survey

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.PollAnalyticsEvent
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.components.AppStateHeader
import com.example.ofcapp.components.RatingCard
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.domain.model.user.User
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import com.example.ofcapp.utils.preview.ScreenPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.poll_not_eligible_desc
import ofcapp.composeapp.generated.resources.poll_not_eligible_title
import ofcapp.composeapp.generated.resources.survey_submit_button
import ofcapp.composeapp.generated.resources.survey_timer_info
import org.jetbrains.compose.resources.stringResource

@Composable
fun SurveyScreen(
    onSubmitVoting: () -> Unit,
    viewModel: SurveyScreenViewModel,
) {
    TrackScreenView(AnalyticsScreen.SURVEY)

    val state = viewModel.state

    LaunchedEffect(state.navigationTarget) {
        if (state.navigationTarget != null) {
            onSubmitVoting()
            viewModel.onEvent(SurveyScreenEvent.ConsumeNavigationTarget)
        }
    }

    SurveyScreenContent(
        state = state,
        onSubmit = {
            AnalyticsManager.logEvent(PollAnalyticsEvent.SURVEY_SUBMIT_CLICKED)
            viewModel.onEvent(SurveyScreenEvent.SubmitRatings)
        },
        onRatingChanged = { playerName, newRating ->
            viewModel.onEvent(SurveyScreenEvent.OnRatingChanged(playerName, newRating))
        },
    )
}

@Composable
internal fun SurveyScreenContent(
    state: SurveyScreenViewState,
    onSubmit: () -> Unit,
    onRatingChanged: (String, Int) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(bottom = DimensionsImplementation.spacing.spacingS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS, Alignment.Top),
    ) {
        when {
            !state.isEligibilityResolved -> CircularProgressIndicator()
            !state.isCurrentUserEligibleForCurrentPoll -> NotAllowedToParticipateComponent()
            else -> SurveyComponent(
                state = state,
                onSubmit = onSubmit,
                onRatingChanged = onRatingChanged,
            )
        }
    }
}

@Composable
private fun SurveyComponent(
    state: SurveyScreenViewState,
    onRatingChanged: (String, Int) -> Unit,
    onSubmit: () -> Unit,
) {
    val sortedUsers = remember(state.users) { state.users.sortedBy { it.name.lowercase() } }
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current

    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = DimensionsImplementation.spacing.spacingS,
                bottom = floatingBottomBarInset,
            ),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            if (state.isVotingActive && state.timeLimitSeconds > 0) {
                item(key = "survey-timer") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
                    ) {
                        LinearWavyProgressIndicator(
                            gapSize = DimensionsImplementation.spacing.spacingXXS,
                            progress = {
                                (state.timeLeftSeconds.toFloat() / state.timeLimitSeconds).coerceIn(0f, 1f)
                            },
                            modifier = Modifier.fillMaxWidth().height(8.dp),
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        )
                        Text(
                            modifier = Modifier.padding(top = DimensionsImplementation.spacing.spacingXXS),
                            text = stringResource(
                                Res.string.survey_timer_info,
                                (state.timeLeftSeconds / 60).toString().padStart(2, '0'),
                                (state.timeLeftSeconds % 60).toString().padStart(2, '0'),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            items(sortedUsers, key = { it.name }) { user ->
                RatingCard(
                    user = user,
                    rating = state.currentRatings[user.name] ?: 0,
                    onRatingChange = { newRating -> onRatingChanged(user.name, newRating) },
                )
            }
            item {
                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
            }
            item {
                if (state.isSubmitLoading) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        CircularProgressIndicator()
                    }
                }
                PrimaryButton(
                    onClick = { onSubmit() },
                    enabled = state.canSubmit,
                    text = stringResource(Res.string.survey_submit_button),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun NotAllowedToParticipateComponent() {
    AppStateHeader(
        title = stringResource(Res.string.poll_not_eligible_title),
        description = stringResource(Res.string.poll_not_eligible_desc),
        icon = Icons.Rounded.HowToVote,
        modifier = Modifier.verticalScroll(rememberScrollState()).padding(
            top = DimensionsImplementation.spacing.spacingS,
            bottom = LocalFloatingBottomBarInset.current,
        ),
    )
}

@ScreenPreviews
@Composable
private fun SurveyComponentPreview() {
    AppPreview {
        val state =
            SurveyScreenViewState
                .empty(
                    users =
                    listOf(
                        User(hostUser = true, name = "Alex", rating = 0),
                        User(hostUser = false, name = "Sam", rating = 0),
                    ),
                ).copy(
                    currentRatings = mapOf("Alex" to 7, "Sam" to 9),
                    isVotingActive = true,
                    timeLeftSeconds = 100,
                    timeLimitSeconds = 300,
                    isVoteStatusResolved = true,
                    isEligibilityResolved = true,
                )
        SurveyScreenContent(
            state = state,
            onRatingChanged = { _, _ -> },
            onSubmit = {},
        )
    }
}

@ComponentPreviews
@Composable
private fun NotAllowedToParticipateComponentPreview() {
    AppPreview {
        NotAllowedToParticipateComponent()
    }
}
