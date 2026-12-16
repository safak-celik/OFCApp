package com.example.clubsrating.utils

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith

fun appScreenTransition(forward: Boolean = true): ContentTransform {
    val direction = if (forward) 1 else -1
    return (
        fadeIn(tween(220)) +
            slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { direction * it / 12 }
        ) togetherWith (
        fadeOut(tween(140)) +
            slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -direction * it / 16 }
        )
}
