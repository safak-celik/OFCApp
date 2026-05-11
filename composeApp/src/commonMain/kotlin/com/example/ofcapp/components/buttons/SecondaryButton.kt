package com.example.ofcapp.components.buttons

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.ofcapp.application.DesktopScreenSize.DESKTOP_BUTTON_SIZE_WIDTH
import com.example.ofcapp.isDesktop
import com.example.ofcapp.utils.AppColors

@Composable
fun SecondaryButton(
    modifier: Modifier = Modifier,
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val isDesktopTarget = remember { isDesktop() }
    val isDark = isSystemInDarkTheme()
    Box(
        modifier =
        if (isDesktopTarget) {
            Modifier
                .fillMaxWidth(DESKTOP_BUTTON_SIZE_WIDTH)
        } else {
            Modifier.wrapContentSize()
        },
    ) {
        val buttonColors =
            ButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurface,
                backgroundColor = Color.Transparent,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                disabledBackgroundColor = Color.LightGray,
                pressedBackgroundColor = if (isDark) AppColors.NeutralCharcoal else Color.LightGray,
                borderColor = MaterialTheme.colorScheme.onSurface,
            )
        BasicButton(
            modifier = modifier,
            text = text,
            buttonColors = buttonColors,
            enabled = enabled,
            onClick = onClick,
        )
    }
}
