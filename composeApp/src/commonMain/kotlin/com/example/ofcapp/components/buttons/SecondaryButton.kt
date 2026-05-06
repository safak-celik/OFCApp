package com.example.ofcapp.components.buttons

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@Composable
fun SecondaryButton(
    modifier: Modifier = Modifier,
    text: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(modifier = Modifier.wrapContentSize()) {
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
