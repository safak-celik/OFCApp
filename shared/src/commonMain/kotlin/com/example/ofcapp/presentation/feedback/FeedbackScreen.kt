package com.example.ofcapp.presentation.feedback

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.RateReview
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.FeatureAnalyticsEvent
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.components.AppCard
import com.example.ofcapp.components.AppStateHeader
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import com.example.ofcapp.utils.preview.ScreenPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.button_close
import ofcapp.composeapp.generated.resources.feedback_design_question
import ofcapp.composeapp.generated.resources.feedback_functionality_question
import ofcapp.composeapp.generated.resources.feedback_overall_question
import ofcapp.composeapp.generated.resources.feedback_prompt_description
import ofcapp.composeapp.generated.resources.feedback_prompt_title
import ofcapp.composeapp.generated.resources.feedback_rating_value
import ofcapp.composeapp.generated.resources.feedback_send_action
import ofcapp.composeapp.generated.resources.feedback_text_hint
import ofcapp.composeapp.generated.resources.feedback_text_label
import org.jetbrains.compose.resources.stringResource

@Composable
fun AnimatedFeedbackScreen(
    visibleState: MutableTransitionState<Boolean>,
    viewModel: FeedbackScreenViewModel,
    onDismiss: () -> Unit,
    onSubmitted: () -> Unit = {},
) {
    AnimatedVisibility(
        visibleState = visibleState,
        enter = slideInVertically(tween(300, easing = FastOutSlowInEasing)) { it },
        exit = slideOutVertically(tween(300, easing = FastOutSlowInEasing)) { it },
    ) {
        FeedbackScreen(
            viewModel = viewModel,
            onDismiss = onDismiss,
            onSubmitted = onSubmitted,
        )
    }
}

@Composable
fun FeedbackScreen(
    viewModel: FeedbackScreenViewModel,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onSubmitted: () -> Unit = {},
) {
    TrackScreenView(AnalyticsScreen.FEEDBACK)

    LaunchedEffect(viewModel.state.submissionSucceeded) {
        if (viewModel.state.submissionSucceeded) onSubmitted()
    }

    FeedbackScreenContent(
        viewModel.state,
        onEvent = {
            if (it == FeedbackScreenEvent.SubmitFeedback) AnalyticsManager.logEvent(FeatureAnalyticsEvent.FEEDBACK_SUBMIT_CLICKED)
            viewModel.onEvent(it)
        },
        onDismiss = {
            AnalyticsManager.logEvent(FeatureAnalyticsEvent.FEEDBACK_CLOSE_CLICKED)
            onDismiss()
        },
        modifier = modifier,
    )
}

@Composable
private fun FeedbackScreenContent(
    state: FeedbackScreenViewState,
    onEvent: (FeedbackScreenEvent) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = DimensionsImplementation.spacing
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding(),
                horizontalArrangement = Arrangement.End,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(Res.string.button_close))
                }
            }
        },
    ) { paddingValues ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = spacing.spacingS)
                    .imePadding(),
        ) {
            FeedbackDialogContent(
                state = state,
                onEvent = onEvent,
                modifier = Modifier.weight(1f),
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(vertical = spacing.spacingXS),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.spacingXXS),
            ) {
                if (state.isSubmitting) {
                    CircularProgressIndicator()
                }
                PrimaryButton(
                    onClick = { onEvent(FeedbackScreenEvent.SubmitFeedback) },
                    enabled = state.canSubmit,
                    text = stringResource(Res.string.feedback_send_action),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun FeedbackDialogContent(
    state: FeedbackScreenViewState,
    onEvent: (FeedbackScreenEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = DimensionsImplementation.spacing
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = spacing.spacingXXS),
        verticalArrangement = Arrangement.spacedBy(spacing.spacingS),
    ) {
        AppStateHeader(
            title = stringResource(Res.string.feedback_prompt_title),
            description = stringResource(Res.string.feedback_prompt_description),
            icon = Icons.Outlined.RateReview,
            compact = true,
        )

        FeedbackRatingQuestion(
            title = stringResource(Res.string.feedback_functionality_question),
            selectedRating = state.functionalityRating,
            onRatingSelected = { onEvent(FeedbackScreenEvent.OnFunctionalityRatingChanged(it)) },
        )
        FeedbackRatingQuestion(
            title = stringResource(Res.string.feedback_design_question),
            selectedRating = state.designRating,
            onRatingSelected = { onEvent(FeedbackScreenEvent.OnDesignRatingChanged(it)) },
        )

        FeedbackRatingQuestion(
            title = stringResource(Res.string.feedback_overall_question),
            selectedRating = state.overallRating,
            onRatingSelected = { onEvent(FeedbackScreenEvent.OnOverallRatingChanged(it)) },
        )

        AppCard(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(spacing.spacingS),
                verticalArrangement = Arrangement.spacedBy(spacing.spacingXXS),
            ) {
                OutlinedTextField(
                    value = state.wishes,
                    onValueChange = { onEvent(FeedbackScreenEvent.OnWishesChanged(it)) },
                    label = { Text(stringResource(Res.string.feedback_text_label)) },
                    placeholder = { Text(stringResource(Res.string.feedback_text_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 4,
                    maxLines = 20,
                    supportingText = {
                        Text("${state.wishesLength}/${FeedbackScreenViewState.MAX_WISHES_LENGTH}")
                    },
                )

                state.errorMessage?.let { message ->
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

@Composable
private fun FeedbackRatingQuestion(
    title: String,
    selectedRating: Int,
    onRatingSelected: (Int) -> Unit,
) {
    val spacing = DimensionsImplementation.spacing
    AppCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(spacing.spacingXXS),
        ) {
            Text(
                text = title,
                style = AppTextStyles.labelLargeBold(),
            )
            Row(
                modifier = Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(spacing.spacing3XS),
            ) {
                for (rating in 1..5) {
                    val selected = rating <= selectedRating
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val ratingDescription = "$title: ${stringResource(Res.string.feedback_rating_value, rating)}"
                    Icon(
                        imageVector = if (selected) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = null,
                        tint = when {
                            isPressed -> lerp(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary, 0.3f)
                            selected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = rating == selectedRating,
                                interactionSource = interactionSource,
                                indication = null,
                                role = Role.RadioButton,
                                onClick = { onRatingSelected(rating) },
                            )
                            .semantics { contentDescription = ratingDescription }
                            .padding(spacing.spacingXXS),
                    )
                }
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun FeedbackScreenPreview() {
    val previewState =
        FeedbackScreenViewState.initial().copy(
            shouldShowPrompt = true,
            designRating = 4,
            functionalityRating = 5,
            overallRating = 4,
            wishes = "Ein Dark-Mode-Toggle und schnellere Ladezeiten waeren super.",
        )

    AppPreview { FeedbackScreenContent(previewState, {}, {}) }
}

@ComponentPreviews
@Composable
private fun FeedbackRatingQuestionPreview() {
    AppPreview { FeedbackRatingQuestion("Wie gefällt dir das Design?", 4, {}) }
}

@ScreenPreviews
@Composable
private fun FeedbackSubmittingScreenPreview() {
    AppPreview {
        FeedbackScreenContent(
            FeedbackScreenViewState.initial().copy(
                shouldShowPrompt = true,
                designRating = 4,
                functionalityRating = 5,
                overallRating = 4,
                isSubmitting = true,
            ),
            {},
            {},
        )
    }
}

@ScreenPreviews
@Composable
private fun FeedbackErrorScreenPreview() {
    AppPreview {
        FeedbackScreenContent(
            FeedbackScreenViewState.initial().copy(
                shouldShowPrompt = true,
                designRating = 4,
                functionalityRating = 5,
                overallRating = 4,
                errorMessage = "Keine Verbindung. Bitte versuche es erneut.",
            ),
            {},
            {},
        )
    }
}
