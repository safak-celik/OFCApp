package com.example.ofcapp.application

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ScreenPreviews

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
        Box(
            modifier = Modifier.fillMaxSize().padding(
                top = DimensionsImplementation.spacing.spacingXS,
                start = DimensionsImplementation.spacing.spacingS,
                end = DimensionsImplementation.spacing.spacingS,
                bottom = DimensionsImplementation.spacing.spacingS,
            ),
        ) {
            content()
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
