package com.example.ofcapp.presentation.onboarding.googleanalytics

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import com.example.ofcapp.components.AppModalBottomSheet
import com.example.ofcapp.components.appGlassPalette
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.presentation.privacy.PrivacyPolicyTextLink
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ScreenPreviews
import kotlinx.coroutines.launch
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.privacy_consent_accept
import ofcapp.composeapp.generated.resources.privacy_consent_decline
import ofcapp.composeapp.generated.resources.privacy_consent_headline_legal
import ofcapp.composeapp.generated.resources.privacy_consent_headline_what
import ofcapp.composeapp.generated.resources.privacy_consent_intro_text
import ofcapp.composeapp.generated.resources.privacy_consent_item_device
import ofcapp.composeapp.generated.resources.privacy_consent_item_interactions
import ofcapp.composeapp.generated.resources.privacy_consent_item_performance
import ofcapp.composeapp.generated.resources.privacy_consent_legal_text
import ofcapp.composeapp.generated.resources.privacy_consent_title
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

    val glass = appGlassPalette()
    val sheetBackgroundColor = if (glass.isEnabled) glass.containerColor else MaterialTheme.colorScheme.surface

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
