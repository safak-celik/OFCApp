package com.example.clubsrating.components.tour

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect

/** Positions of the marked elements that are currently on screen, and the one the tour is pointing at. */
@Stable
class TourTargetRegistry {
    var active: TourTarget? by mutableStateOf(null)

    private val entries = mutableStateMapOf<TourTarget, Entry>()

    fun boundsOf(target: TourTarget): Rect? = entries[target]?.bounds

    internal fun update(
        target: TourTarget,
        owner: Any,
        bounds: Rect,
    ) {
        entries[target] = Entry(owner, bounds)
    }

    // During a screen transition the next owner may register before the previous one is disposed.
    internal fun remove(
        target: TourTarget,
        owner: Any,
    ) {
        if (entries[target]?.owner === owner) entries.remove(target)
    }

    private data class Entry(val owner: Any, val bounds: Rect)
}

val LocalTourTargets = staticCompositionLocalOf<TourTargetRegistry?> { null }
