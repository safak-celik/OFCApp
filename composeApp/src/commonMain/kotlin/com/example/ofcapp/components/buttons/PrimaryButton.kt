package com.example.ofcapp.components.buttons

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.example.ofcapp.isDesktop
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.DesktopScreenSize.DESKTOP_BUTTON_SIZE_WIDTH
import com.example.ofcapp.utils.isAppInDarkTheme
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.preview_primary_button
import org.jetbrains.compose.resources.stringResource

@Composable
fun PrimaryButton(
    modifier: Modifier = Modifier,
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val isDesktopTarget = remember { isDesktop() }
    val isDark = isAppInDarkTheme()

    val buttonColors =
        ButtonColors(
            contentColor = if (isDark) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
            backgroundColor = if (isDark) AppColors.PrimaryGreenDeep else AppColors.PrimaryGreen,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledBackgroundColor = if (isDark) Color(0xFF424242) else Color.LightGray,
            pressedBackgroundColor = AppColors.PrimaryGreenDark,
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

@Preview
@Composable
private fun PrimaryButtonPreview() {
    PrimaryButton(
        modifier = Modifier.fillMaxWidth(),
        text = stringResource(Res.string.preview_primary_button),
        onClick = {},
    )
}
