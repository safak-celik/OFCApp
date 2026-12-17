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

/** Marks an element as [target] of a guided tour and scrolls it into view while the tour points at it. */
fun Modifier.tourTarget(target: TourTarget): Modifier = composed {
    val registry = LocalTourTargets.current ?: return@composed Modifier
    val owner = remember { Any() }
    val requester = remember { BringIntoViewRequester() }
    DisposableEffect(registry, target) {
        onDispose { registry.remove(target, owner) }
    }
    val isActive = registry.active == target
    LaunchedEffect(isActive) {
        if (!isActive) return@LaunchedEffect
        // Let the screen transition settle first.
        delay(400.milliseconds)
        requester.bringIntoView()
    }
    Modifier
        .bringIntoViewRequester(requester)
        .onGloballyPositioned { registry.update(target, owner, it.boundsInRoot()) }
}
