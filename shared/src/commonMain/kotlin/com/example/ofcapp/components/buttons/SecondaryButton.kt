package com.example.ofcapp.components.buttons

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ofcapp.components.appGlassPalette
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews

@Composable
fun SecondaryButton(
    modifier: Modifier = Modifier,
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val glass = appGlassPalette()
    val buttonColors = ButtonColors(
        contentColor = MaterialTheme.colorScheme.primary,
        backgroundColor = if (glass.isEnabled) {
            glass.containerColor.copy(alpha = 0.76f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        disabledBackgroundColor = MaterialTheme.colorScheme.surface,
        pressedBackgroundColor = if (glass.isEnabled) {
            glass.containerColor.copy(alpha = 0.9f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        borderColor = glass.borderColor,
        disabledBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
        glossBrush = glass.glossBrush.takeIf { glass.isEnabled },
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

@ComponentPreviews
@Composable
private fun SecondaryButtonPreview() {
    AppPreview { SecondaryButton(text = "Abbrechen", onClick = {}) }
}

@ComponentPreviews
@Composable
private fun SecondaryButtonDisabledPreview() {
    AppPreview { SecondaryButton(text = "Abbrechen", enabled = false, onClick = {}) }
}
