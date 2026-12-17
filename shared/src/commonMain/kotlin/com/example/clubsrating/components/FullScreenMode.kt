package com.example.clubsrating.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/**
 * Holds the screen that currently covers the whole window, on top of the app's bars. What is below stays composed, so
 * it is unchanged, including its scroll position, once the cover is gone.
 */
@Stable
class FullScreenController {
    private var owner: Any? = null

    var isVisible: Boolean by mutableStateOf(false)
        private set

    /** Kept after hiding, because it is still needed while it slides out. */
    internal var content: (@Composable () -> Unit)? by mutableStateOf(null)
        private set

    fun show(
        owner: Any,
        content: @Composable () -> Unit,
    ) {
        this.owner = owner
        this.content = content
        isVisible = true
    }

    /** Only the current owner can hide: during a transition the next screen may have taken over already. */
    fun hide(owner: Any) {
        if (this.owner !== owner) return
        this.owner = null
        isVisible = false
    }
}

val LocalFullScreenController = staticCompositionLocalOf<FullScreenController?> { null }

/** Shows [content] over the whole window, sliding up from the bottom while [visible] and back down afterwards. */
@Composable
fun FullScreenOverlay(
    visible: Boolean,
    content: @Composable () -> Unit,
) {
    val controller = LocalFullScreenController.current ?: return
    val owner = remember { Any() }
    val currentContent by rememberUpdatedState(content)
    val stableContent: @Composable () -> Unit = remember { { currentContent() } }
    SideEffect {
        if (visible) controller.show(owner, stableContent) else controller.hide(owner)
    }
    DisposableEffect(controller) {
        onDispose { controller.hide(owner) }
    }
}

/** Draws whatever [controller] is showing. Placed once, above the app's content. */
@Composable
fun FullScreenHost(controller: FullScreenController) {
    AnimatedVisibility(
        visible = controller.isVisible,
        enter = slideInVertically(tween(durationMillis = 380, easing = FastOutSlowInEasing)) { height -> height },
        exit = slideOutVertically(tween(durationMillis = 320, easing = FastOutSlowInEasing)) { height -> height },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(appDesignStyle().backgroundBrush)
                // Touches on empty areas must not reach the screen below.
                .pointerInput(Unit) { detectTapGestures {} },
        ) {
            controller.content?.invoke()
        }
    }
}
