package com.example.clubsrating.components.buttons

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.example.clubsrating.components.LoadingSpinner
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.utils.LocalLiquidGlassEnabled
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews

@Composable
fun PrimaryButton(
    modifier: Modifier = Modifier,
    text: String,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    onClick: () -> Unit,
) {
    val style = appDesignStyle()
    // Neutral grey instead of a pale primary tint, so a disabled button does not read as a secondary action.
    val disabledContent = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
    val disabledBackground = MaterialTheme.colorScheme.surfaceContainerHighest
    val baseColors =
        ButtonColors(
            contentColor = MaterialTheme.colorScheme.onPrimary,
            backgroundColor = MaterialTheme.colorScheme.primary,
            disabledContentColor = disabledContent,
            disabledBackgroundColor = disabledBackground,
            pressedBackgroundColor = lerp(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary, 0.08f),
            borderColor = style.primaryButtonBorderColor,
            disabledBorderColor = style.primaryButtonDisabledBorderColor,
            glossBrush = style.primaryButtonGlossBrush,
        )
    // While loading the button keeps its normal look but cannot be pressed again.
    val buttonColors = if (isLoading) {
        baseColors.copy(
            disabledContentColor = baseColors.contentColor,
            disabledBackgroundColor = baseColors.backgroundColor,
            disabledBorderColor = baseColors.borderColor,
        )
    } else {
        baseColors
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        BasicButton(
            modifier = Modifier.fillMaxWidth(),
            text = text,
            buttonColors = buttonColors,
            enabled = enabled && !isLoading,
            content = { buttonText, contentColor ->
                if (isLoading) {
                    LoadingSpinner(color = contentColor, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                } else {
                    ButtonText(text = buttonText, contentColor = contentColor, modifier = Modifier)
                }
            },
            onClick = onClick,
        )
    }
}

@Composable
internal fun AppAdaptivePrimaryButton(
    modifier: Modifier = Modifier,
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    if (LocalLiquidGlassEnabled.current) {
        PrimaryButton(
            modifier = modifier,
            text = text,
            enabled = enabled,
            onClick = onClick,
        )
    } else {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier.focusRing(CircleShape),
        ) {
            Text(text)
        }
    }
}

@ComponentPreviews
@Composable
private fun PrimaryButtonPreview() {
    AppPreview {
        PrimaryButton(modifier = Modifier.fillMaxWidth(), text = "Primary Button", onClick = {})
    }
}

@ComponentPreviews
@Composable
private fun PrimaryButtonDisabledPreview() {
    AppPreview { PrimaryButton(text = "Weiter", enabled = false, onClick = {}) }
}
