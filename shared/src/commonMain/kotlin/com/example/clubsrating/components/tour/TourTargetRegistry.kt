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

    /** Also true for steps that point at nothing. */
    var isTourRunning: Boolean by mutableStateOf(false)

    private val entries = mutableStateMapOf<Key, Entry>()

    /** The area covered by all visible parts of [target], or null if none is on screen. */
    fun boundsOf(target: TourTarget): Rect? = entries.entries
        .filter { (key, entry) -> key.target == target && !entry.bounds.isEmpty }
        .map { it.value.bounds }
        .reduceOrNull { all, part ->
            Rect(minOf(all.left, part.left), minOf(all.top, part.top), maxOf(all.right, part.right), maxOf(all.bottom, part.bottom))
        }

    internal fun update(
        target: TourTarget,
        part: Int,
        owner: Any,
        bounds: Rect,
    ) {
        entries[Key(target, part)] = Entry(owner, bounds)
    }

    // During a screen transition the next owner may register before the previous one is disposed.
    internal fun remove(
        target: TourTarget,
        part: Int,
        owner: Any,
    ) {
        val key = Key(target, part)
        if (entries[key]?.owner === owner) entries.remove(key)
    }

    private data class Key(val target: TourTarget, val part: Int)

    private data class Entry(val owner: Any, val bounds: Rect)
}

val LocalTourTargets = staticCompositionLocalOf<TourTargetRegistry?> { null }
