package com.example.clubsrating.presentation.survey

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.poll_not_eligible_desc
import clubsrating.composeapp.generated.resources.poll_not_eligible_title
import clubsrating.composeapp.generated.resources.survey_submit_button
import clubsrating.composeapp.generated.resources.survey_timer_info
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.application.LocalFloatingBottomBarInset
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.RatingCard
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.components.error.ReportActionError
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.dimensions.VerticalSpacerXS
import com.example.clubsrating.domain.model.user.User
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import com.example.clubsrating.utils.preview.ScreenPreviews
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

    ReportActionError(
        key = "survey_submit",
        error = state.submitFailure?.let { ScreenError(it.error, isAction = true) },
        occurrence = state.submitFailure?.id,
        onDismiss = { viewModel.onEvent(SurveyScreenEvent.DismissSubmitError) },
        // A queued ballot is sent by itself; sending it again would not help.
        onRetry = if (state.submitFailure?.error == AppError.SEND_PENDING) null else ({ viewModel.onEvent(SurveyScreenEvent.SubmitRatings) }),
    )
    ReportActionError(
        key = "survey_end",
        error = state.endFailure?.let { ScreenError(it.error, isAction = true) },
        occurrence = state.endFailure?.id,
        onDismiss = { viewModel.onEvent(SurveyScreenEvent.DismissEndError) },
        onRetry = { viewModel.onEvent(SurveyScreenEvent.EndPollAsHost) },
    )

    SurveyScreenContent(
        state = state,
        onSubmit = {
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
                VerticalSpacerXS()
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
