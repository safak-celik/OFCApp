package com.example.ofcapp.components.buttons

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.ofcapp.application.DesktopScreenSize.DESKTOP_BUTTON_SIZE_WIDTH
import com.example.ofcapp.isDesktop

@Composable
fun SecondaryButton(
    modifier: Modifier = Modifier,
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val isDesktopTarget = remember { isDesktop() }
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
                contentColor = Color.Black,
                backgroundColor = Color.Transparent,
                disabledContentColor = Color.Black,
                disabledBackgroundColor = Color.LightGray,
                pressedBackgroundColor = Color.LightGray,
                borderColor = Color.Black,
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
