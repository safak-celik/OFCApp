package com.example.clubsrating.presentation.onboarding.googleanalytics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.privacy_consent_accept
import clubsrating.composeapp.generated.resources.privacy_consent_decline
import clubsrating.composeapp.generated.resources.privacy_consent_headline_legal
import clubsrating.composeapp.generated.resources.privacy_consent_headline_what
import clubsrating.composeapp.generated.resources.privacy_consent_intro_text
import clubsrating.composeapp.generated.resources.privacy_consent_item_device
import clubsrating.composeapp.generated.resources.privacy_consent_item_interactions
import clubsrating.composeapp.generated.resources.privacy_consent_item_performance
import clubsrating.composeapp.generated.resources.privacy_consent_legal_text
import clubsrating.composeapp.generated.resources.privacy_consent_title
import com.example.clubsrating.components.AppModalBottomSheet
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.components.buttons.PrimaryButton
import com.example.clubsrating.components.buttons.SecondaryButton
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.presentation.privacy.PrivacyPolicyTextLink
import com.example.clubsrating.utils.AppTextStyles
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyConsentSheet(
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    val sheetState =
        rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            confirmValueChange = { it != SheetValue.Hidden },
        )
    val scope = rememberCoroutineScope()

    fun dismissWith(action: () -> Unit) {
        scope.launch {
            sheetState.hide()
            action()
        }
    }

    val sheetBackgroundColor = appDesignStyle().surfaceColor

    AppModalBottomSheet(
        onDismissRequest = {},
        scrimColor = Color.Black.copy(alpha = 0.5f),
        sheetState = sheetState,
        dragHandle = null,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val maxSheetHeight = maxHeight * 0.8f

            Column(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxSheetHeight)
                    .background(sheetBackgroundColor)
                    .verticalScroll(rememberScrollState())
                    .padding(all = DimensionsImplementation.spacing.spacingM)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Titel
                Text(
                    text = stringResource(Res.string.privacy_consent_title),
                    style = AppTextStyles.titleMediumBold(),
                    textAlign = TextAlign.Center,
                )
                HorizontalDivider()

                Text(
                    style = AppTextStyles.bodySmall(),
                    textAlign = TextAlign.Center,
                    text = stringResource(Res.string.privacy_consent_intro_text),
                )
                // Abschnitt: Welche Daten werden erfasst?
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(Res.string.privacy_consent_headline_what),
                        style = AppTextStyles.bodyMediumSemiBold(),
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(Res.string.privacy_consent_item_interactions),
                        textAlign = TextAlign.Center,
                        style = AppTextStyles.bodySmall(),
                    )
                    Text(
                        text = stringResource(Res.string.privacy_consent_item_device),
                        textAlign = TextAlign.Center,
                        style = AppTextStyles.bodySmall(),
                    )
                    Text(
                        text = stringResource(Res.string.privacy_consent_item_performance),
                        textAlign = TextAlign.Center,
                        style = AppTextStyles.bodySmall(),
                    )
                }

                // Abschnitt: Rechtsgrundlage
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = stringResource(Res.string.privacy_consent_headline_legal),
                        style = AppTextStyles.bodyMediumSemiBold(),
                    )
                    Text(
                        text = stringResource(Res.string.privacy_consent_legal_text),
                        textAlign = TextAlign.Center,
                        style = AppTextStyles.bodySmall(),
                    )
                }
                PrivacyPolicyTextLink()
                // Buttons
                PrimaryButton(
                    text = stringResource(Res.string.privacy_consent_accept),
                    onClick = { dismissWith(onAccept) },
                    modifier = Modifier.fillMaxWidth(),
                )
                SecondaryButton(
                    text = stringResource(Res.string.privacy_consent_decline),
                    onClick = { dismissWith(onDecline) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun PrivacyConsentSheetPreview() {
    AppPreview {
        PrivacyConsentSheet(
            onAccept = {},
            onDecline = {},
        )
    }
}
