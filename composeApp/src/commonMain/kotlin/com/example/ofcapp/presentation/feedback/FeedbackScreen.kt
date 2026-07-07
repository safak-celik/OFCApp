package com.example.ofcapp.presentation.feedback

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.feedback_design_question
import ofcapp.composeapp.generated.resources.feedback_functionality_question
import ofcapp.composeapp.generated.resources.feedback_overall_question
import ofcapp.composeapp.generated.resources.feedback_prompt_description
import ofcapp.composeapp.generated.resources.feedback_prompt_title
import ofcapp.composeapp.generated.resources.feedback_send_action
import ofcapp.composeapp.generated.resources.feedback_text_hint
import ofcapp.composeapp.generated.resources.feedback_text_label
import org.jetbrains.compose.resources.stringResource

@Composable
fun FeedbackScreen(
    viewModel: FeedbackScreenViewModel,
    modifier: Modifier = Modifier,
) {
    TrackScreenView(AnalyticsScreen.FEEDBACK)

    val state = viewModel.state

    if (!state.shouldShowPrompt) return

    Scaffold(
        modifier = modifier.fillMaxSize(),
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(DimensionsImplementation.spacing.spacingS)
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FeedbackDialogContent(
                state = state,
                onEvent = viewModel::onEvent,
                modifier = Modifier.weight(1f),
            )

            PrimaryButton(
                onClick = { viewModel.onEvent(FeedbackScreenEvent.SubmitFeedback) },
                enabled = state.canSubmit,
                text = stringResource(Res.string.feedback_send_action),
                modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
            )
        }
    }
}

@Composable
private fun FeedbackDialogContent(
    state: FeedbackScreenViewState,
    onEvent: (FeedbackScreenEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(Res.string.feedback_prompt_title),
            style = AppTextStyles.headlineMediumBold(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(text = "😊", fontSize = 48.sp)
            Text(text = "😐", fontSize = 48.sp)
            Text(text = "😞", fontSize = 48.sp)
        }
        Text(
            text = stringResource(Res.string.feedback_prompt_description),
            textAlign = TextAlign.Center,
            style = AppTextStyles.bodyLarge(),
        )

        FeedbackRatingQuestion(
            title = stringResource(Res.string.feedback_design_question),
            selectedRating = state.designRating,
            onRatingSelected = { onEvent(FeedbackScreenEvent.OnDesignRatingChanged(it)) },
        )

        FeedbackRatingQuestion(
            title = stringResource(Res.string.feedback_functionality_question),
            selectedRating = state.functionalityRating,
            onRatingSelected = { onEvent(FeedbackScreenEvent.OnFunctionalityRatingChanged(it)) },
        )

        FeedbackRatingQuestion(
            title = stringResource(Res.string.feedback_overall_question),
            selectedRating = state.overallRating,
            onRatingSelected = { onEvent(FeedbackScreenEvent.OnOverallRatingChanged(it)) },
        )

        Surface(
            modifier = Modifier.fillMaxWidth().border(
                0.75.dp,
                MaterialTheme.colorScheme.outline,
                RoundedCornerShape(DimensionsImplementation.spacing.spacingS),
            ),
            shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingS),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = DimensionsImplementation.spacing.spacing4XS,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(10.dp),
            ) {
                OutlinedTextField(
                    value = state.wishes,
                    onValueChange = { onEvent(FeedbackScreenEvent.OnWishesChanged(it)) },
                    label = { Text(stringResource(Res.string.feedback_text_label)) },
                    placeholder = { Text(stringResource(Res.string.feedback_text_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 6,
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
        if (state.isSubmitting) {
            CircularProgressIndicator()
        }
        Spacer(Modifier.height(DimensionsImplementation.spacing.spacingXXS))
    }
}

@Composable
private fun FeedbackRatingQuestion(
    title: String,
    selectedRating: Int,
    onRatingSelected: (Int) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth().border(
            0.75.dp,
            MaterialTheme.colorScheme.outline,
            RoundedCornerShape(DimensionsImplementation.spacing.spacingS),
        ),
        shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingS),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = DimensionsImplementation.spacing.spacing4XS,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
        ) {
            Text(
                modifier = Modifier.padding(
                    top = DimensionsImplementation.spacing.spacing3XS,
                    start = DimensionsImplementation.spacing.spacingXS,
                ),
                text = title,
                style = AppTextStyles.labelLargeBold(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                for (rating in 1..5) {
                    val selected = rating <= selectedRating
                    IconButton(onClick = { onRatingSelected(rating) }) {
                        Icon(
                            imageVector = if (selected) Icons.Filled.Star else Icons.Outlined.StarOutline,
                            contentDescription = null,
                            tint = if (selected) AppColors.AccentColor else MaterialTheme.colorScheme.outline,
                        )
                    }
                }
            }
        }
    }
}

@Preview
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

    Surface {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FeedbackDialogContent(
                state = previewState,
                onEvent = {},
                modifier = Modifier.weight(1f),
            )

            PrimaryButton(
                onClick = {},
                enabled = previewState.canSubmit,
                text = stringResource(Res.string.feedback_send_action),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
