package com.example.clubsrating.base

import androidx.lifecycle.viewModelScope
import com.example.clubsrating.utils.RememberedInstance
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class BaseViewModelTest {
    private object State : BaseViewState

    private object Event : BaseEvent

    private class TestViewModel : BaseViewModel<State, Event>(State) {
        var polls = 0
        var saved = false
        val serverAnswer = CompletableDeferred<Unit>()

        override fun onEvent(event: Event) = Unit

        fun startPolling() {
            viewModelScope.launch {
                while (true) {
                    polls++
                    delay(10_000)
                }
            }
        }

        fun save() {
            launchAction {
                serverAnswer.await()
                saved = true
            }
        }
    }

    private val viewModel = TestViewModel()
    private val remembered = RememberedInstance(viewModel)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        remembered.onForgotten()
        Dispatchers.resetMain()
    }

    @Test
    fun backgroundWorkStopsWhenTheScreenIsGone() = runTest {
        viewModel.startPolling()
        advanceTimeBy(25_000)
        assertEquals(3, viewModel.polls)

        remembered.onForgotten()
        advanceTimeBy(600_000)

        assertEquals(3, viewModel.polls)
    }

    @Test
    fun anActionThatIsRunningFinishesAfterTheScreenIsGone() = runTest {
        viewModel.save()
        runCurrent()
        assertFalse(viewModel.saved)

        remembered.onForgotten()
        viewModel.serverAnswer.complete(Unit)
        advanceUntilIdle()

        assertTrue(viewModel.saved)
    }
}
