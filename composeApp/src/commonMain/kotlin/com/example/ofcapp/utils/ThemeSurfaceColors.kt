package com.example.ofcapp.utils

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

@Composable
fun cardContainerColor(baseColor: Color = MaterialTheme.colorScheme.surface): Color {
    val subtlePrimaryTint = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
    return subtlePrimaryTint.compositeOver(baseColor)
}
