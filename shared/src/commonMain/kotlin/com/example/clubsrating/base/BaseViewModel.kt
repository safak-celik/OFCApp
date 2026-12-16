package com.example.clubsrating.base

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

interface BaseEvent

interface BaseViewState

abstract class BaseViewModel<ViewState : BaseViewState, Event : BaseEvent>(initialState: ViewState) : ViewModel() {
    private val _state: MutableState<ViewState> = mutableStateOf(initialState)
    val state: ViewState get() = _state.value

    // Lazy like viewModelScope, so that creating a ViewModel does not need a main dispatcher.
    private val actionScope by lazy { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }

    /**
     * Runs something the user asked for, such as saving or voting. Unlike work in `viewModelScope` it is not cancelled
     * when the screen goes away, which may happen in the middle of it or even because of it.
     *
     * Listeners, timers, polling and loading data for the screen belong in `viewModelScope`.
     */
    protected fun launchAction(block: suspend CoroutineScope.() -> Unit): Job = actionScope.launch(block = block)

    protected fun updateState(update: ViewState.() -> ViewState) {
        _state.value = _state.value.update()
    }

    abstract fun onEvent(event: Event)
}
