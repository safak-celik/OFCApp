package com.example.ofcapp.application

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.isDesktop
import com.example.ofcapp.utils.DesktopScreenSize.DESKTOP_CONTENT_WIDTH_FRACTION

@Composable
fun AppScreenContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val isDesktopTarget = remember { isDesktop() }

    Box(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier =
            if (isDesktopTarget) {
                Modifier
                    .fillMaxWidth(DESKTOP_CONTENT_WIDTH_FRACTION)
                    .fillMaxHeight()
                    .padding(
                        start = DimensionsImplementation.spacing.spacingS,
                        end = DimensionsImplementation.spacing.spacingS,
                        top = DimensionsImplementation.spacing.spacingS,
                    )
            } else {
                Modifier.fillMaxSize().padding(
                    start = DimensionsImplementation.spacing.spacingS,
                    end = DimensionsImplementation.spacing.spacingS,
                    top = DimensionsImplementation.spacing.spacingS,
                )
            },
        ) {
            content()
        }
    }
}
