package com.example.ofcapp.screens.survey

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.poll_view_results
import ofcapp.composeapp.generated.resources.survey_thank_you_ended
import ofcapp.composeapp.generated.resources.survey_thank_you_saved
import ofcapp.composeapp.generated.resources.survey_thank_you_time_left
import ofcapp.composeapp.generated.resources.survey_thank_you_title
import ofcapp.composeapp.generated.resources.survey_thank_you_wait
import org.jetbrains.compose.resources.stringResource

@Composable
fun SurveyThankYouScreen(
    isVotingActive: Boolean,
    timeLeftSeconds: Int,
    onNavigateToSummaryScreen: () -> Unit
) {
    Text(
        stringResource(Res.string.survey_thank_you_title),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center
    )
    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

    Text(
        stringResource(Res.string.survey_thank_you_saved),
        style = MaterialTheme.typography.bodyLarge
    )
    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))

    if (isVotingActive) {
        Text(
            text = stringResource(Res.string.survey_thank_you_time_left, timeLeftSeconds.coerceAtLeast(0)),
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacing3XS))
    }

    Text(
        if (isVotingActive) stringResource(Res.string.survey_thank_you_wait) else stringResource(Res.string.survey_thank_you_ended),
        style = MaterialTheme.typography.bodyMedium
    )

    Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingL))
    PrimaryButton(
        text = stringResource(Res.string.poll_view_results),
        onClick = onNavigateToSummaryScreen,
        modifier = Modifier.fillMaxWidth()
    )
}

