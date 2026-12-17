package com.example.clubsrating.application

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews

/** Widest a screen's content gets. Anything beyond that becomes margin on both sides. */
internal object ContentWidth {
    /** Lists, forms and other single-column screens. */
    val Readable = 720.dp

    /** Screens that split into two columns on tablets. */
    val Wide = 1200.dp
}

/**
 * The content grows with the window until it reaches [maxContentWidth] and is centered from then on, so a larger
 * window never leaves less room for it.
 */
internal fun adaptiveScreenHorizontalPadding(
    maxWidth: Dp,
    maxContentWidth: Dp = ContentWidth.Readable,
): Dp = max(DimensionsImplementation.spacing.spacingS, (maxWidth - maxContentWidth) / 2)

@Composable
fun AppScreenContainer(
    modifier: Modifier = Modifier,
    maxContentWidth: Dp = ContentWidth.Readable,
    content: @Composable () -> Unit,
) {
    val style = appDesignStyle()
    // Animated, because screens of different widths share one container while they transition.
    val contentWidth by animateDpAsState(maxContentWidth, label = "contentWidth")
    Box(
        modifier = modifier.fillMaxSize().background(style.backgroundBrush),
        contentAlignment = Alignment.TopCenter,
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(
                top = DimensionsImplementation.spacing.spacing4XS,
                bottom = DimensionsImplementation.spacing.spacingS + DimensionsImplementation.spacing.spacing2XS,
            ),
        ) {
            val horizontalPadding = adaptiveScreenHorizontalPadding(maxWidth, contentWidth)

            Box(
                modifier = Modifier.fillMaxSize().padding(horizontal = horizontalPadding),
            ) {
                content()
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun AppScreenContainerPreview() {
    AppPreview {
        AppScreenContainer { Text("Example United", style = MaterialTheme.typography.headlineSmall) }
    }
}
