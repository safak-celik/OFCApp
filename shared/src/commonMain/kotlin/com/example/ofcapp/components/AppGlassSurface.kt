package com.example.ofcapp.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.CircleShape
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
import com.example.ofcapp.utils.LocalLiquidGlassEnabled
import com.example.ofcapp.utils.cardContainerColor
import com.example.ofcapp.utils.isAppInDarkTheme

internal data class AppDesignStyle(
    val fillBrush: Brush,
    val glossBrush: Brush,
    val borderColor: Color,
    val containerColor: Color,
    val tintedCardContainerColor: Color,
    val backgroundBrush: Brush,
    val glassBackgroundColor: Color,
    val surfaceColor: Color,
    val topBarContainerColor: Color,
    val navigationRailContainerColor: Color,
    val navigationRailDividerColor: Color,
    val navigationBarContainerBrush: Brush,
    val navigationBarBorderColor: Color,
    val navigationBarBlurRadius: Float,
    val secondaryButtonBackgroundColor: Color,
    val secondaryButtonPressedBackgroundColor: Color,
    val primaryButtonBorderColor: Color?,
    val primaryButtonDisabledBorderColor: Color?,
    val primaryButtonGlossBrush: Brush?,
    val secondaryButtonGlossBrush: Brush?,
    val filterChipContainerColor: Color,
    val chartPlotBackgroundColor: Color,
    val ratingGridBackgroundColor: Color,
    val ratingUnselectedColor: Color,
    val ratingSelectedBorderColor: Color,
    val ratingUnselectedBorderColor: Color,
    val selectionCardSelectedColor: Color,
    val selectionCardBorderColor: Color,
    val selectionCardSelectedBorderColor: Color,
    val selectionCardShadowElevation: Dp,
    val summaryContainerColor: Color,
    val highlightedSummaryContainerColor: Color,
    val homeVotingActionContainerColor: Color,
    val homeVotingActionContentColor: Color,
    val homeVotingActionBorder: BorderStroke?,
    val comparisonSelectedContentColor: Color,
    val floatingActionButtonContainerColor: Color,
    val floatingActionButtonContentColor: Color,
    val floatingActionButtonBorderColor: Color,
    val floatingActionButtonShape: Shape,
    val bottomSheetDragHandleColor: Color,
    val bottomSheetDragHandleLineColor: Color,
)

@Composable
internal fun appDesignStyle(): AppDesignStyle {
    val isEnabled = LocalLiquidGlassEnabled.current
    val isDarkTheme = isAppInDarkTheme()
    val neutralContainerColor = if (isDarkTheme) Color(0xFF2C2F34) else Color(0xFFF8F9FB)
    val primary = MaterialTheme.colorScheme.primary
    val containerColor =
        if (isEnabled) {
            lerp(
                neutralContainerColor,
                primary,
                if (isDarkTheme) 0.07f else 0.055f,
            )
        } else {
            cardContainerColor()
        }
    val fillBrush =
        if (isEnabled) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (isDarkTheme) 0.06f else 0.12f),
                    Color.White.copy(alpha = if (isDarkTheme) 0.025f else 0.04f),
                ),
            )
        } else {
            SolidColor(Color.Transparent)
        }
    val glossBrush =
        if (isEnabled) {
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = if (isDarkTheme) 0.1f else 0.24f),
                0.2f to Color.White.copy(alpha = if (isDarkTheme) 0.04f else 0.08f),
                0.58f to Color.Transparent,
                1f to Color.Black.copy(alpha = 0.025f),
            )
        } else {
            SolidColor(Color.Transparent)
        }
    val backgroundBrush =
        if (isEnabled) {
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
        }
    val navigationBarContainerBrush =
        if (isEnabled) {
            fillBrush
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    cardContainerColor().copy(alpha = 0.97f),
                    MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
                ),
            )
        }

    return AppDesignStyle(
        fillBrush = fillBrush,
        glossBrush = glossBrush,
        borderColor = if (isEnabled) containerColor else MaterialTheme.colorScheme.outlineVariant,
        containerColor = containerColor,
        tintedCardContainerColor =
            if (isEnabled) lerp(containerColor, primary, 0.12f) else cardContainerColor(),
        backgroundBrush = backgroundBrush,
        glassBackgroundColor = if (isEnabled) containerColor else Color.Transparent,
        surfaceColor = if (isEnabled) containerColor else MaterialTheme.colorScheme.surface,
        topBarContainerColor = if (isEnabled) Color.Transparent else MaterialTheme.colorScheme.background,
        navigationRailContainerColor =
            if (isEnabled) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLow,
        navigationRailDividerColor =
            if (isEnabled) containerColor.copy(alpha = 0.5f) else Color.Transparent,
        navigationBarContainerBrush = navigationBarContainerBrush,
        navigationBarBorderColor = if (isEnabled) containerColor else MaterialTheme.colorScheme.outlineVariant,
        navigationBarBlurRadius = if (isEnabled) 40f else 32f,
        secondaryButtonBackgroundColor = lerp(
            if (isEnabled) containerColor.copy(alpha = 0.76f) else MaterialTheme.colorScheme.surfaceContainerLow,
            primary,
            0.12f,
        ),
        secondaryButtonPressedBackgroundColor =
            if (isEnabled) containerColor.copy(alpha = 0.9f) else MaterialTheme.colorScheme.surfaceContainerHighest,
        primaryButtonBorderColor = MaterialTheme.colorScheme.primary.takeIf { isEnabled },
        primaryButtonDisabledBorderColor = MaterialTheme.colorScheme.surfaceVariant.takeIf { isEnabled },
        primaryButtonGlossBrush = glossBrush.takeIf { isEnabled },
        secondaryButtonGlossBrush = glossBrush.takeIf { isEnabled },
        filterChipContainerColor =
            if (isEnabled) containerColor.copy(alpha = 0.48f) else MaterialTheme.colorScheme.surfaceContainerLow,
        chartPlotBackgroundColor = if (isEnabled) Color.Transparent else containerColor,
        ratingGridBackgroundColor = if (isEnabled) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh,
        ratingUnselectedColor =
            if (isEnabled) containerColor.copy(alpha = 0.48f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        ratingSelectedBorderColor =
            if (isEnabled) primary else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.3f),
        ratingUnselectedBorderColor =
            if (isEnabled) containerColor.copy(alpha = 0.48f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        selectionCardSelectedColor =
            if (isEnabled) lerp(containerColor, primary, 0.14f) else MaterialTheme.colorScheme.surfaceContainerHighest,
        selectionCardBorderColor = if (isEnabled) containerColor else MaterialTheme.colorScheme.outlineVariant,
        selectionCardSelectedBorderColor = if (isEnabled) lerp(containerColor, primary, 0.14f) else primary,
        selectionCardShadowElevation = if (isEnabled) 2.dp else 0.dp,
        summaryContainerColor = containerColor,
        highlightedSummaryContainerColor =
            if (isEnabled) containerColor else MaterialTheme.colorScheme.surfaceContainerHigh,
        homeVotingActionContainerColor =
            if (isEnabled) containerColor else MaterialTheme.colorScheme.secondaryContainer,
        homeVotingActionContentColor =
            if (isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSecondaryContainer,
        homeVotingActionBorder = BorderStroke(1.dp, containerColor).takeIf { isEnabled },
        comparisonSelectedContentColor =
            if (isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSecondaryContainer,
        floatingActionButtonContainerColor =
            if (isEnabled) containerColor else MaterialTheme.colorScheme.primaryContainer,
        floatingActionButtonContentColor =
            if (isEnabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimaryContainer,
        floatingActionButtonBorderColor = if (isEnabled) containerColor else Color.Transparent,
        floatingActionButtonShape =
            if (isEnabled) MaterialTheme.shapes.large else CircleShape,
        bottomSheetDragHandleColor =
            if (isEnabled) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
        bottomSheetDragHandleLineColor =
            if (isEnabled) containerColor.copy(alpha = 0.6f) else Color.Transparent,
    )
}

@Composable
internal fun appCardContainerColor(): Color {
    return appDesignStyle().tintedCardContainerColor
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
    val style = appDesignStyle()
    val isGlassEnabled = LocalLiquidGlassEnabled.current
    val glassFillColor = glassContainerColor ?: style.containerColor
    Surface(
        modifier = modifier,
        shape = shape,
        color = if (isGlassEnabled) glassFillColor else legacyContainerColor,
        contentColor = contentColor,
        border = if (isGlassEnabled) BorderStroke(1.dp, glassFillColor) else legacyBorder,
        shadowElevation = if (isGlassEnabled) shadowElevation else 0.dp,
        tonalElevation = if (isGlassEnabled) 0.dp else legacyTonalElevation,
    ) {
        Box(
            modifier = Modifier.drawBehind { drawRect(brush = style.glossBrush) },
            content = content,
        )
    }
}

@Composable
internal fun Modifier.appGlassBackground(shape: Shape): Modifier {
    val style = appDesignStyle()
    return clip(shape)
        .background(style.glassBackgroundColor)
        .drawBehind { drawRect(brush = style.glossBrush) }
}

@Composable
internal fun Modifier.appGlassBackground(): Modifier {
    val style = appDesignStyle()
    return drawBehind {
        drawRect(brush = style.fillBrush)
        drawRect(brush = style.glossBrush)
    }
}
