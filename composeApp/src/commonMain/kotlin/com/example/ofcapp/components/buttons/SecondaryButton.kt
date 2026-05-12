package com.example.ofcapp.components.buttons

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ofcapp.isDesktop
import com.example.ofcapp.utils.DesktopScreenSize.DESKTOP_BUTTON_SIZE_WIDTH

@Composable
fun SecondaryButton(
    modifier: Modifier = Modifier,
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val isDesktopTarget = remember { isDesktop() }

    val buttonColors = ButtonColors(
        contentColor = MaterialTheme.colorScheme.onSurface,
        backgroundColor = MaterialTheme.colorScheme.surface,
        disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
        disabledBackgroundColor = MaterialTheme.colorScheme.surface,
        pressedBackgroundColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
        borderColor = MaterialTheme.colorScheme.outline,
        disabledBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
    )

    Box(
        modifier = modifier.then(
            if (isDesktopTarget) {
                Modifier.fillMaxWidth(DESKTOP_BUTTON_SIZE_WIDTH)
            } else {
                Modifier
            },
        ),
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
