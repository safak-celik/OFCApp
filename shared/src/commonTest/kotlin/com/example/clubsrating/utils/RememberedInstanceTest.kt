package com.example.clubsrating.utils

import androidx.lifecycle.ViewModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class RememberedInstanceTest {
    private class CountingViewModel : ViewModel() {
        var clearedTimes = 0

        override fun onCleared() {
            clearedTimes++
        }
    }

    private val viewModel = CountingViewModel()

    @Test
    fun aViewModelStaysAliveWhileItIsRemembered() {
        val remembered = RememberedInstance(viewModel)

        remembered.onRemembered()

        assertSame(viewModel, remembered.instance)
        assertEquals(0, viewModel.clearedTimes)
    }

    @Test
    fun aViewModelIsClearedWhenItLeavesTheComposition() {
        val remembered = RememberedInstance(viewModel)

        remembered.onRemembered()
        remembered.onForgotten()

        assertEquals(1, viewModel.clearedTimes)
    }

    @Test
    fun aViewModelIsClearedWhenItsCompositionIsAbandoned() {
        RememberedInstance(viewModel).onAbandoned()

        assertEquals(1, viewModel.clearedTimes)
    }

    @Test
    fun otherInstancesAreLeftAlone() {
        val repository = Any()
        val remembered = RememberedInstance(repository)

        remembered.onRemembered()
        remembered.onForgotten()

        assertSame(repository, remembered.instance)
    }
}
