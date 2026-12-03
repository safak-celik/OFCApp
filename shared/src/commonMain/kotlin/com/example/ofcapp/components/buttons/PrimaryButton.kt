package com.example.ofcapp.components.buttons

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import com.example.ofcapp.components.appDesignStyle
import com.example.ofcapp.utils.LocalLiquidGlassEnabled
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews

@Composable
fun PrimaryButton(
    modifier: Modifier = Modifier,
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val style = appDesignStyle()
    val buttonColors =
        ButtonColors(
            contentColor = MaterialTheme.colorScheme.onPrimary,
            backgroundColor = MaterialTheme.colorScheme.primary,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledBackgroundColor = MaterialTheme.colorScheme.surfaceVariant,
            pressedBackgroundColor = lerp(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary, 0.08f),
            borderColor = style.primaryButtonBorderColor,
            disabledBorderColor = style.primaryButtonDisabledBorderColor,
            glossBrush = style.primaryButtonGlossBrush,
        )

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        BasicButton(
            modifier = Modifier.fillMaxWidth(),
            text = text,
            buttonColors = buttonColors,
            enabled = enabled,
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
            modifier = modifier,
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
