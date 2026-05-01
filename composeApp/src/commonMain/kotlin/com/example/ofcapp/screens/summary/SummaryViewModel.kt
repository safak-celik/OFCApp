package com.example.ofcapp.screens.summary

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.firebase.FirestorePollRepository
import com.example.ofcapp.firebase.LoadCurrentPollSummaryUseCase
import com.example.ofcapp.firebase.PollRepository
import kotlinx.coroutines.launch

class SummaryViewModel(
    private val repository: PollRepository = FirestorePollRepository(),
    private val loadCurrentPollSummaryUseCase: LoadCurrentPollSummaryUseCase = LoadCurrentPollSummaryUseCase(repository),
    initialState: SummaryViewState = SummaryViewState.empty()
) : BaseViewModel<SummaryViewState, SummaryScreenEvent>(initialState = initialState) {

    init {
        loadSummary()
    }

    override fun onEvent(event: SummaryScreenEvent) {
        when (event) {
            SummaryScreenEvent.RefreshSummaryScreen -> loadSummary()
            SummaryScreenEvent.ConsumeErrorMessage -> updateState { copy(errorMessage = null) }
        }
    }

    private fun loadSummary() {
        updateState { copy(isLoading = true, errorMessage = null) }

        viewModelScope.launch {
            val result = loadCurrentPollSummaryUseCase()
            result
                .onSuccess { summaryEntries ->
                    updateState {
                        copy(
                            summaryEntries = summaryEntries,
                            isLoading = false,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { throwable ->
                    updateState {
                        copy(
                            isLoading = false,
                            errorMessage = throwable.message ?: "Auswertung konnte nicht geladen werden."
                        )
                    }
                }
        }
    }
}

