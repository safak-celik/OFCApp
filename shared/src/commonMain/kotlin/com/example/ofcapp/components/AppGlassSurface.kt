package com.example.ofcapp.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ofcapp.utils.isAppInDarkTheme
import com.example.ofcapp.utils.cardContainerColor
import com.example.ofcapp.utils.LocalLiquidGlassEnabled

internal data class AppGlassPalette(
    val fillBrush: Brush,
    val glossBrush: Brush,
    val borderColor: Color,
    val containerColor: Color,
    val backgroundBrush: Brush,
    val isEnabled: Boolean,
)

@Composable
internal fun appGlassPalette(): AppGlassPalette {
    val isEnabled = LocalLiquidGlassEnabled.current
    val isDarkTheme = isAppInDarkTheme()
    val neutralContainerColor = if (isDarkTheme) Color(0xFF2C2F34) else Color(0xFFF8F9FB)
    val containerColor =
        if (isEnabled) {
            lerp(
                neutralContainerColor,
                MaterialTheme.colorScheme.primary,
                if (isDarkTheme) 0.07f else 0.055f,
            )
        } else {
            cardContainerColor()
        }

    return AppGlassPalette(
        fillBrush =
            if (isEnabled) {
                Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = if (isDarkTheme) 0.06f else 0.12f),
                        Color.White.copy(alpha = if (isDarkTheme) 0.025f else 0.04f),
                    ),
                )
            } else {
                SolidColor(Color.Transparent)
            },
        glossBrush =
            if (isEnabled) {
                Brush.verticalGradient(
                    0f to Color.White.copy(alpha = if (isDarkTheme) 0.1f else 0.24f),
                    0.2f to Color.White.copy(alpha = if (isDarkTheme) 0.04f else 0.08f),
                    0.58f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.025f),
                )
            } else {
                SolidColor(Color.Transparent)
            },
        borderColor = if (isEnabled) containerColor else MaterialTheme.colorScheme.outlineVariant,
        containerColor = containerColor,
        backgroundBrush = if (isEnabled) {
            Brush.verticalGradient(
                if (isDarkTheme) {
                    listOf(Color(0xFF202227), Color(0xFF181A1D))
                } else {
                    listOf(Color(0xFFF8F9FB), Color(0xFFF1F3F6))
                },
            )
        } else {
            Brush.verticalGradient(
                listOf(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.colorScheme.background),
            )
        },
        isEnabled = isEnabled,
    )
}

@Composable
internal fun appGlassCardContainerColor(): Color {
    val glass = appGlassPalette()
    return if (glass.isEnabled) {
        lerp(glass.containerColor, MaterialTheme.colorScheme.primary, 0.12f)
    } else {
        cardContainerColor()
    }
}

@Composable
fun AppGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    shadowElevation: Dp = 2.dp,
    legacyContainerColor: Color = cardContainerColor(),
    legacyTonalElevation: Dp = 0.dp,
    legacyBorder: BorderStroke? = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    glassContainerColor: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val glass = appGlassPalette()
    val glassFillColor = glassContainerColor ?: glass.containerColor
    Surface(
        modifier = modifier,
        shape = shape,
        color = if (glass.isEnabled) glassFillColor else legacyContainerColor,
        contentColor = contentColor,
        border = if (glass.isEnabled) BorderStroke(1.dp, glassFillColor) else legacyBorder,
        shadowElevation = if (glass.isEnabled) shadowElevation else 0.dp,
        tonalElevation = if (glass.isEnabled) 0.dp else legacyTonalElevation,
    ) {
        Box(
            modifier = Modifier.drawBehind { drawRect(brush = glass.glossBrush) },
            content = content,
        )
    }
}

@Composable
internal fun Modifier.appGlassBackground(shape: Shape): Modifier {
    val glass = appGlassPalette()
    return clip(shape)
        .background(glass.containerColor)
        .drawBehind { drawRect(brush = glass.glossBrush) }
}

@Composable
internal fun Modifier.appGlassBackground(): Modifier {
    val glass = appGlassPalette()
    return drawBehind {
        drawRect(brush = glass.fillBrush)
        drawRect(brush = glass.glossBrush)
    }
}
