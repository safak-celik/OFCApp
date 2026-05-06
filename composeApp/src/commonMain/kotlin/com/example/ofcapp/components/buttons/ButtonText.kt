package com.example.ofcapp.components.buttons

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign

@Composable
internal fun ButtonText(
    text: String,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    NormalButtonText(
        text = text,
        contentColor = contentColor,
        modifier = modifier,
    )
}

@Composable
internal fun NormalButtonText(
    text: String,
    contentColor: Color,
    textStyle: TextStyle = TextStyle.Default,
    modifier: Modifier = Modifier,
) {
    BasicText(
        modifier = modifier,
        text = text,
        color = { contentColor },
        style = textStyle.copy(textAlign = TextAlign.Center),
    )
}
