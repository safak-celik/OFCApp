package com.example.clubsrating.components

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.a11y_loading
import org.jetbrains.compose.resources.stringResource

/** Indeterminate spinner that screen readers announce as "Loading"; use it where no text next to it says what is loading. */
@Composable
fun LoadingSpinner(
    modifier: Modifier = Modifier,
    color: Color = ProgressIndicatorDefaults.circularColor,
    strokeWidth: Dp = ProgressIndicatorDefaults.CircularStrokeWidth,
) {
    val description = stringResource(Res.string.a11y_loading)
    CircularProgressIndicator(
        modifier = modifier.semantics {
            contentDescription = description
            liveRegion = LiveRegionMode.Polite
        },
        color = color,
        strokeWidth = strokeWidth,
    )
}

/** Indeterminate bar that screen readers announce as "Loading". */
@Composable
fun LoadingBar(modifier: Modifier = Modifier) {
    val description = stringResource(Res.string.a11y_loading)
    LinearProgressIndicator(
        modifier = modifier.semantics {
            contentDescription = description
            liveRegion = LiveRegionMode.Polite
        },
    )
}
