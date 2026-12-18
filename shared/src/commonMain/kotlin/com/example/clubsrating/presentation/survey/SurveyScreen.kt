package com.example.clubsrating.presentation.survey

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.poll_not_eligible_desc
import clubsrating.composeapp.generated.resources.poll_not_eligible_title
import clubsrating.composeapp.generated.resources.survey_ending_soon
import clubsrating.composeapp.generated.resources.survey_incomplete_continue
import clubsrating.composeapp.generated.resources.survey_incomplete_submit
import clubsrating.composeapp.generated.resources.survey_incomplete_text
import clubsrating.composeapp.generated.resources.survey_incomplete_title
import clubsrating.composeapp.generated.resources.survey_progress
import clubsrating.composeapp.generated.resources.survey_submit_button
import clubsrating.composeapp.generated.resources.survey_timer_info
import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.analytics.TrackScreenView
import com.example.clubsrating.application.LocalFloatingBottomBarInset
import com.example.clubsrating.components.AppCard
import com.example.clubsrating.components.AppStateHeader
import com.example.clubsrating.components.LoadingSpinner
import com.example.clubsrating.components.RatingCard
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.components.error.ReportActionError
import com.example.clubsrating.components.error.ScreenError
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.domain.model.user.User
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews
import com.example.clubsrating.utils.preview.ScreenPreviews
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun SurveyScreen(
    onSubmitVoting: () -> Unit,
    onVotingClosed: (endedByHost: Boolean) -> Unit,
    viewModel: SurveyScreenViewModel,
) {
    TrackScreenView(AnalyticsScreen.SURVEY)

    val state = viewModel.state

    LaunchedEffect(state.navigationTarget) {
        val target = state.navigationTarget ?: return@LaunchedEffect
        viewModel.onEvent(SurveyScreenEvent.ConsumeNavigationTarget)
        when (target) {
            SurveyNavigationTarget.SUMMARY_SCREEN -> onSubmitVoting()
            SurveyNavigationTarget.TIME_UP -> onVotingClosed(false)
            SurveyNavigationTarget.ENDED_BY_HOST -> onVotingClosed(true)
        }
    }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(state.isEndingSoon) {
        if (state.isEndingSoon) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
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
        onRatingCleared = { playerName ->
            viewModel.onEvent(SurveyScreenEvent.ClearRating(playerName))
        },
    )
}

@Composable
internal fun SurveyScreenContent(
    state: SurveyScreenViewState,
    onSubmit: () -> Unit,
    onRatingChanged: (String, Int) -> Unit,
    onRatingCleared: (String) -> Unit = {},
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS, Alignment.Top),
    ) {
        when {
            !state.isEligibilityResolved -> LoadingSpinner()
            !state.isCurrentUserEligibleForCurrentPoll -> NotAllowedToParticipateComponent()
            else -> SurveyComponent(
                state = state,
                onSubmit = onSubmit,
                onRatingChanged = onRatingChanged,
                onRatingCleared = onRatingCleared,
            )
        }
    }
}

@Composable
private fun SurveyComponent(
    state: SurveyScreenViewState,
    onRatingChanged: (String, Int) -> Unit,
    onRatingCleared: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    val sortedUsers = remember(state.users) { state.users.sortedBy { it.name.lowercase() } }
    val floatingBottomBarInset = LocalFloatingBottomBarInset.current

    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                top = DimensionsImplementation.spacing.spacingS,
                bottom = DimensionsImplementation.spacing.spacingXS,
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
                            color = if (state.isEndingSoon) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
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
                            color = if (state.isEndingSoon) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            items(sortedUsers, key = { it.name }) { user ->
                RatingCard(
                    user = user,
                    rating = state.currentRatings[user.name] ?: 0,
                    onRatingChange = { newRating -> onRatingChanged(user.name, newRating) },
                    onRatingClear = { onRatingCleared(user.name) },
                )
            }
        }
        SubmitBar(
            state = state,
            onSubmit = onSubmit,
            modifier = Modifier.padding(bottom = floatingBottomBarInset),
        )
    }
}

/** Stays below the list, so it is always clear how far the ballot is and where to send it. */
@Composable
private fun SubmitBar(
    state: SurveyScreenViewState,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = DimensionsImplementation.spacing
    val total = state.users.size
    val rated = state.ratedCount
    var isConfirmingIncomplete by remember(state.currentPollId) { mutableStateOf(false) }
    if (isConfirmingIncomplete) {
        IncompleteBallotDialog(
            missing = total - rated,
            onConfirm = {
                isConfirmingIncomplete = false
                onSubmit()
            },
            onDismiss = { isConfirmingIncomplete = false },
        )
    }
    AppCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(spacing.spacingXS),
            verticalArrangement = Arrangement.spacedBy(spacing.spacingXXS),
        ) {
            if (total > 0) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = stringResource(Res.string.survey_progress, rated, total),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    // The timer at the top may be scrolled away, so the last seconds are also shown here.
                    if (state.isEndingSoon) {
                        Text(
                            text = stringResource(Res.string.survey_ending_soon, state.timeLeftSeconds),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { rated.toFloat() / total },
                    modifier = Modifier.fillMaxWidth(),
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    drawStopIndicator = {},
                )
            }
            PrimaryButton(
                onClick = { if (rated < total) isConfirmingIncomplete = true else onSubmit() },
                enabled = state.canSubmit,
                isLoading = state.isSubmitLoading,
                text = stringResource(Res.string.survey_submit_button),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun IncompleteBallotDialog(
    missing: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.survey_incomplete_title), modifier = Modifier.semantics { heading() }) },
        text = { Text(pluralStringResource(Res.plurals.survey_incomplete_text, missing, missing)) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.focusRing(CircleShape)) { Text(stringResource(Res.string.survey_incomplete_submit)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.focusRing(CircleShape)) {
                Text(stringResource(Res.string.survey_incomplete_continue))
            }
        },
    )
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
