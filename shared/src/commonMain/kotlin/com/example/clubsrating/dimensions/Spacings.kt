package com.example.clubsrating.dimensions

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal object DimensionsImplementation : Dimensions {
    override val spacing: SpacingDimension
        get() = SpacingDimension()
}

interface Dimensions {
    val spacing: SpacingDimension
}

@Immutable
data class SpacingDimension(
    val spacing4XL: Dp = 96.dp,
    val spacing3XL: Dp = 64.dp,
    val spacingXXL: Dp = 48.dp,
    val spacingXL: Dp = 40.dp,
    val spacingL: Dp = 32.dp,
    val spacingM: Dp = 24.dp,
    val spacingS: Dp = 16.dp,
    val spacingXS: Dp = 12.dp,
    val spacingXXS: Dp = 8.dp,
    val spacing2XS: Dp = 6.dp,
    val spacing3XS: Dp = 4.dp,
    val spacing4XS: Dp = 2.dp,
)
