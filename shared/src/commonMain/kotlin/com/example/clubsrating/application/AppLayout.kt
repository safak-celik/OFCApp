package com.example.clubsrating.application

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.dimensions.DimensionsImplementation
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews

internal fun adaptiveScreenHorizontalPadding(maxWidth: Dp): Dp = when {
    maxWidth < 600.dp -> DimensionsImplementation.spacing.spacingS
    maxWidth < 840.dp -> DimensionsImplementation.spacing.spacing4XL
    maxWidth < 1200.dp -> 108.dp
    else -> 250.dp
}

@Composable
fun AppScreenContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val style = appDesignStyle()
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
            val horizontalPadding = adaptiveScreenHorizontalPadding(maxWidth)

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
