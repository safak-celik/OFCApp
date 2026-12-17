package com.example.clubsrating.components.tour

import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

/**
 * Marks an element as [target] of a guided tour. Elements with the same target and different [part]s are highlighted
 * together; the first part is scrolled into view while the tour points at the target.
 */
fun Modifier.tourTarget(
    target: TourTarget,
    part: Int = 0,
): Modifier = composed {
    val registry = LocalTourTargets.current ?: return@composed Modifier
    val owner = remember { Any() }
    val requester = remember { BringIntoViewRequester() }
    DisposableEffect(registry, target, part) {
        onDispose { registry.remove(target, part, owner) }
    }
    val isActive = part == 0 && registry.active == target
    LaunchedEffect(isActive) {
        if (!isActive) return@LaunchedEffect
        // Let the screen transition settle first.
        delay(400.milliseconds)
        requester.bringIntoView()
    }
    Modifier
        .bringIntoViewRequester(requester)
        .onGloballyPositioned { registry.update(target, part, owner, it.boundsInRoot()) }
}
