package com.example.ofcapp.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun Card(
    backgroundColor: Color = Color(0xFFFFFFFF),
    borderEnabled: Boolean = true,
    shadow: Boolean = borderEnabled,
    cornerRadius: Dp = 8.dp,
    shape: RoundedCornerShape = RoundedCornerShape(cornerRadius),
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val shadowElevation = if (shadow) 3.dp else 0.dp

    val cardModifier = modifier
        .shadow(shadowElevation, spotColor = Color(0xFF565656), shape = shape)
        .clip(shape)
        .background(color = backgroundColor, shape = shape)
        .conditionalBorder(borderEnabled, 1.dp, color = Color(0xFFE3E3E3), shape = shape)
        .conditionalPadding(borderEnabled, 1.dp)
        .fillMaxWidth()

    Box(
        modifier = cardModifier,
        contentAlignment = Alignment.TopStart,
    ) {
        content()
    }
}


internal fun Modifier.conditionalBorder(
    enabled: Boolean,
    width: Dp,
    color: Color,
    shape: Shape,
) = run {
    if (enabled) {
        border(
            width = width,
            color = color,
            shape = shape,
        )
    } else {
        this
    }
}

internal fun Modifier.conditionalPadding(
    enabled: Boolean,
    padding: Dp,
) = run {
    if (enabled) {
        padding(padding)
    } else {
        this
    }
}
