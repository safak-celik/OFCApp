package com.example.clubsrating.components.buttons

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Indication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ComponentPreviews

fun Modifier.conditionallyClickable(
    interactionSource: MutableInteractionSource,
    indication: Indication?,
    enabled: Boolean = true,
    focusable: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onClick: () -> Unit,
) = if (enabled) {
    // Only ever switch focus off: a parent (for example a hidden screen behind an overlay) may already have done so.
    focusProperties { if (!focusable) canFocus = false }
        .clickable(
            interactionSource = interactionSource,
            indication = indication,
            enabled = enabled,
            onClickLabel = onClickLabel,
            role = role,
            onClick = onClick,
        )
} else {
    // "mergeDescendants = true" because setting clickable makes descendants to be merged,
    // and we don't want different behavior when "enabled" parameter is set to false.
    semantics(mergeDescendants = true) {
        disabled()
        if (role != null) {
            this.role = role
        }
    }
}

data class ButtonColors(
    val contentColor: Color,
    val pressedContentColor: Color = contentColor,
    val disabledContentColor: Color = contentColor,
    val backgroundColor: Color,
    val disabledBackgroundColor: Color = backgroundColor,
    val pressedBackgroundColor: Color = backgroundColor,
    val borderColor: Color? = null,
    val innerFocusedBorderColor: Color = Color.Transparent,
    val disabledBorderColor: Color? = null,
    val glossBrush: Brush? = null,
) {
    companion object {
        val Default = @Composable {
            ButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurface,
                backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                borderColor = MaterialTheme.colorScheme.outline,
            )
        }
    }
}

@Composable
internal fun BasicButton(
    modifier: Modifier = Modifier,
    text: String,
    buttonColors: ButtonColors = ButtonColors.Default.invoke(),
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    BasicButton(
        modifier = modifier,
        text = text,
        buttonColors = buttonColors,
        enabled = enabled,
        content = { buttonText, contentColor ->
            ButtonText(
                text = buttonText,
                contentColor = contentColor,
                modifier = Modifier,
            )
        },
        onClick = onClick,
    )
}

@Composable
internal fun BasicButton(
    modifier: Modifier = Modifier,
    text: String,
    buttonColors: ButtonColors = ButtonColors.Default.invoke(),
    enabled: Boolean = true,
    content: @Composable (text: String, contentColor: Color) -> Unit,
    onClick: () -> Unit = {},
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.98f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "ButtonScaleAnimation",
    )

    val contentColor = when {
        !enabled -> buttonColors.disabledContentColor
        pressed -> buttonColors.pressedContentColor
        else -> buttonColors.contentColor
    }

    val backgroundColor by animateColorAsState(
        targetValue = when {
            !enabled -> buttonColors.disabledBackgroundColor
            pressed -> buttonColors.pressedBackgroundColor
            else -> buttonColors.backgroundColor
        },
        label = "ButtonBackground",
    )

    val borderColor = when {
        !enabled -> buttonColors.disabledBorderColor ?: buttonColors.borderColor
        else -> buttonColors.borderColor
    }

    val shape = MaterialTheme.shapes.medium

    val buttonModifier = modifier
        .scale(scale)
        .clip(shape)
        .focusRing(shape)
        .conditionallyClickable(
            interactionSource = interactionSource,
            indication = ripple(color = contentColor.copy(alpha = 0.2f)),
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        )
        .defaultMinSize(minHeight = 52.dp)
        .background(
            color = backgroundColor,
        )
        .then(
            buttonColors.glossBrush?.let { brush ->
                Modifier.drawBehind { drawRect(brush = brush) }
            } ?: Modifier,
        )
        .then(
            if (borderColor != null) {
                Modifier.border(
                    width = 1.dp,
                    color = borderColor,
                    shape = shape,
                )
            } else {
                Modifier
            },
        )
        .padding(horizontal = DimensionsImplementation.spacing.spacingS, vertical = DimensionsImplementation.spacing.spacingXS)

    Box(
        modifier = buttonModifier,
        contentAlignment = Alignment.Center,
        content = {
            content(text, contentColor)
        },
    )
}

@ComponentPreviews
@Composable
private fun BasicButtonEnabledPreview() {
    AppPreview { BasicButton(text = "Weiter", enabled = true, onClick = {}) }
}

@ComponentPreviews
@Composable
private fun BasicButtonDisabledPreview() {
    AppPreview { BasicButton(text = "Weiter", enabled = false, onClick = {}) }
}
