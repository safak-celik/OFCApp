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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.PollAnalyticsEvent
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.application.LocalFloatingBottomBarInset
import com.example.ofcapp.application.withAdditionalBottomPadding
import com.example.ofcapp.components.RatingCard
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.isDesktop
import com.example.ofcapp.user.User
import com.example.ofcapp.utils.AppTextStyles
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.poll_not_eligible_desc
import ofcapp.composeapp.generated.resources.poll_not_eligible_title
import ofcapp.composeapp.generated.resources.survey_submit_button
import org.jetbrains.compose.resources.stringResource
import kotlin.collections.sortedBy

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

    Column(
        modifier = Modifier.fillMaxSize().padding(bottom = DimensionsImplementation.spacing.spacingS),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS, Alignment.Top),
    ) {
        if (!state.isCurrentUserEligibleForCurrentPoll) {
            NotAllowedToParticipateComponent()
        } else {
            SurveyComponent(
                state = viewModel.state,
                onSubmit = {
                    AnalyticsManager.logEvent(PollAnalyticsEvent.SURVEY_SUBMIT_CLICKED)
                    viewModel.onEvent(SurveyScreenEvent.SubmitRatings)
                },
                onRatingChanged = { playerName, newRating ->
                    viewModel.onEvent(SurveyScreenEvent.OnRatingChanged(playerName, newRating))
                },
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
    val isDesktopTarget = remember { isDesktop() }
    val sortedUsers = remember(state.users) { state.users.sortedBy { it.name.lowercase() } }

    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BoxWithConstraints(modifier = Modifier.weight(1f)) {
            val useTwoColumns = isDesktopTarget && maxWidth >= 560.dp && sortedUsers.size > 1

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = DimensionsImplementation.spacing.spacingS)
                    .withAdditionalBottomPadding(LocalFloatingBottomBarInset.current),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
            ) {
                if (useTwoColumns) {
                    val rows = sortedUsers.chunked(2)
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
                    items(sortedUsers, key = { it.name }) { user ->
                        RatingCard(
                            user = user,
                            rating = state.currentRatings[user.name] ?: 0,
                            onRatingChange = { newRating -> onRatingChanged(user.name, newRating) },
                        )
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
                }
                item {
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
        }
    }
}

@Composable
private fun NotAllowedToParticipateComponent() {
    Column(
        Modifier.fillMaxWidth(),
    ) {
        Text(
            text = stringResource(Res.string.poll_not_eligible_title),
            style = AppTextStyles.headlineSmallBold(),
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
