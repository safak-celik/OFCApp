package com.example.ofcapp.presentation.login.component

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews

@Composable
fun LoginDataLoadingAnimation(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "player-data-loading")
    val alpha =
        transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 850),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "player-data-alpha",
        )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
    ) {
        repeat(2) {
            Box(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .alpha(alpha.value)
                    .background(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(6.dp),
                    ),
            )
        }
    }
}

@ComponentPreviews
@Composable
private fun LoginDataLoadingAnimationPreview() = AppPreview {
    LoginDataLoadingAnimation()
}
