package com.example.ofcapp.application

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ScreenPreviews

internal fun adaptiveScreenHorizontalPadding(maxWidth: Dp): Dp = when {
    maxWidth < 600.dp -> DimensionsImplementation.spacing.spacingS
    maxWidth < 840.dp -> DimensionsImplementation.spacing.spacingXL
    maxWidth < 1200.dp -> DimensionsImplementation.spacing.spacing4XL
    else -> ((maxWidth - 1040.dp) / 2).coerceAtLeast(DimensionsImplementation.spacing.spacing3XL)
}

@Composable
fun AppScreenContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier.fillMaxSize().background(
            Brush.verticalGradient(
                listOf(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.colorScheme.background),
            ),
        ),
        contentAlignment = Alignment.TopCenter,
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(
                top = DimensionsImplementation.spacing.spacingXS,
                bottom = DimensionsImplementation.spacing.spacingS,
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
