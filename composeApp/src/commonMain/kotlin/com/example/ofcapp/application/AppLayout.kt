package com.example.ofcapp.application

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.ofcapp.dimensions.DimensionsImplementation

@Composable
fun AppScreenContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier =
            Modifier.fillMaxSize().padding(
                start = DimensionsImplementation.spacing.spacingS,
                end = DimensionsImplementation.spacing.spacingS,
                top = DimensionsImplementation.spacing.spacingS,
            ),
        ) {
            content()
        }
    }
}
