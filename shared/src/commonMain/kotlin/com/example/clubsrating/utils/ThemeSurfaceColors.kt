package com.example.clubsrating.utils

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

@Composable
fun cardContainerColor(baseColor: Color = MaterialTheme.colorScheme.surface): Color {
    val subtlePrimaryTint = MaterialTheme.colorScheme.primary.copy(alpha = if (isAppInDarkTheme()) 0.045f else 0.018f)
    return subtlePrimaryTint.compositeOver(baseColor)
}
