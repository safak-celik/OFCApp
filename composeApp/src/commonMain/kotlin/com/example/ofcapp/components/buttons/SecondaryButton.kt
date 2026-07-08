package com.example.ofcapp.components.buttons

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.ofcapp.utils.AppColors

@Composable
fun SecondaryButton(
    modifier: Modifier = Modifier,
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val buttonColors = ButtonColors(
        contentColor = MaterialTheme.colorScheme.onSurface,
        backgroundColor = MaterialTheme.colorScheme.surface,
        disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        disabledBackgroundColor = MaterialTheme.colorScheme.surface,
        pressedBackgroundColor = AppColors.PrimaryColor.copy(alpha = 0.12f),
        borderColor = AppColors.PrimaryColor,
        disabledBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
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

@Preview
@Composable
private fun SecondaryButtonPreview() {
    SecondaryButton(
        text = "Abbrechen",
        onClick = {},
    )
}
