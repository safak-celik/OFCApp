package com.example.ofcapp.base

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel

interface BaseEvent
interface BaseViewState

abstract class BaseViewModel <ViewState : BaseViewState, Event : BaseEvent>(
    initialState: ViewState,
) : ViewModel() {
    private val _state: MutableState<ViewState> = mutableStateOf(initialState)
    val state: ViewState get() = _state.value

    protected fun updateState(update: ViewState.() -> ViewState) {
        _state.value = _state.value.update()
    }

    abstract fun onEvent(event: Event)
}
