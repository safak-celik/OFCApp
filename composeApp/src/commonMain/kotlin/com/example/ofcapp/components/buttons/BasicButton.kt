package com.example.ofcapp.components.buttons

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Indication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.isAppInDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

fun Modifier.conditionallyClickable(
    interactionSource: MutableInteractionSource,
    indication: Indication?,
    enabled: Boolean = true,
    focusable: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onClick: () -> Unit,
) = if (enabled) {
    focusProperties { canFocus = focusable }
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

@Composable
fun InteractionSource.collectPressedAsState(delay: Duration = 150.milliseconds): State<Boolean> {
    val pressed = remember { mutableStateOf(false) }

    LaunchedEffect(this) {
        interactions.collectLatest { interaction ->
            launch {
                if (interaction is PressInteraction.Press) {
                    pressed.value = true
                } else if (interaction is PressInteraction) {
                    delay(delay.inWholeMilliseconds.milliseconds)
                    pressed.value = false
                }
            }
        }
    }

    return pressed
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
    val pressed by interactionSource.collectPressedAsState()
    val isDark = isAppInDarkTheme()

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "ButtonScaleAnimation",
    )

    val elevation by animateDpAsState(
        targetValue = if (pressed || !enabled) 0.dp else 6.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "ButtonElevationAnimation",
    )

    val contentColor = when {
        !enabled -> buttonColors.disabledContentColor
        pressed -> buttonColors.pressedContentColor
        else -> buttonColors.contentColor
    }

    val backgroundColor = when {
        !enabled -> buttonColors.disabledBackgroundColor
        pressed -> buttonColors.pressedBackgroundColor
        else -> buttonColors.backgroundColor
    }

    val borderColor = when {
        !enabled -> buttonColors.disabledBorderColor ?: buttonColors.borderColor
        else -> buttonColors.borderColor
    }

    val shape = RoundedCornerShape(DimensionsImplementation.spacing.spacingL)

    val buttonModifier = modifier
        .scale(scale)
        .shadow(
            elevation = elevation,
            shape = shape,
            clip = false,
            // Im Light Mode normal schwarz, im Dark Mode ein sehr weiches Weiß oder die Button-Farbe
            ambientColor = if (isDark) Color.White.copy(alpha = 0.05f) else Color.Black,
            spotColor = if (isDark) Color.White.copy(alpha = 0.1f) else Color.Black,
        )
        .clip(shape)
        .conditionallyClickable(
            interactionSource = interactionSource,
            indication = ripple(color = contentColor.copy(alpha = 0.2f)),
            enabled = enabled,
            role = Role.Button,
            onClick = onClick,
        )
        .defaultMinSize(minHeight = DimensionsImplementation.spacing.spacingXXL)
        .background(
            color = backgroundColor,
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

    Box(
        modifier = buttonModifier,
        contentAlignment = Alignment.Center,
        content = {
            content(text, contentColor)
        },
    )
}

@Preview
@Composable
private fun BasicButtonEnabledPreview() {
    BasicButton(
        text = "Weiter",
        enabled = true,
        onClick = {},
    )
}

@Preview
@Composable
private fun BasicButtonDisabledPreview() {
    BasicButton(
        text = "Weiter",
        enabled = false,
        onClick = {},
    )
}
