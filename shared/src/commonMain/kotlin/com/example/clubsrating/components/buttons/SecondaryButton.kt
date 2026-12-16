package com.example.clubsrating.components.buttons

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews

@Composable
fun SecondaryButton(
    modifier: Modifier = Modifier,
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val style = appDesignStyle()
    val buttonColors = ButtonColors(
        contentColor = MaterialTheme.colorScheme.primary,
        backgroundColor = style.secondaryButtonBackgroundColor,
        disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        disabledBackgroundColor = MaterialTheme.colorScheme.surface,
        pressedBackgroundColor = style.secondaryButtonPressedBackgroundColor,
        borderColor = style.borderColor,
        disabledBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
        glossBrush = style.secondaryButtonGlossBrush,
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
