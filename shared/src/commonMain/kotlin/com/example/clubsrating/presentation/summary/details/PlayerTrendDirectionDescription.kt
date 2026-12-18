package com.example.clubsrating.presentation.summary.details

import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.a11y_trend_down
import clubsrating.composeapp.generated.resources.a11y_trend_flat
import clubsrating.composeapp.generated.resources.a11y_trend_up
import org.jetbrains.compose.resources.StringResource

/** Screen-reader text for the trend arrow, which would otherwise convey the direction by icon and color only. */
fun PlayerTrendDirection.descriptionRes(): StringResource = when (this) {
    PlayerTrendDirection.UP -> Res.string.a11y_trend_up
    PlayerTrendDirection.FLAT -> Res.string.a11y_trend_flat
    PlayerTrendDirection.DOWN -> Res.string.a11y_trend_down
}
