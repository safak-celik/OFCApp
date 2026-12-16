package com.example.clubsrating.utils

import androidx.compose.runtime.RememberObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore

/**
 * Ties [instance] to the composition that remembers it. A ViewModel that is only remembered belongs to no
 * ViewModelStore, so without this it would never be cleared and its listeners would run for the rest of the process.
 */
@PublishedApi
internal class RememberedInstance<T : Any>(val instance: T) : RememberObserver {
    private val store = (instance as? ViewModel)?.let { viewModel -> ViewModelStore().apply { put("instance", viewModel) } }

    override fun onRemembered() = Unit

    override fun onForgotten() {
        store?.clear()
    }

    override fun onAbandoned() {
        store?.clear()
    }
}
