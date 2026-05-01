package com.example.ofcapp.screens.summary

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.firebase.PlayerSummary

data class SummaryViewState(
    val summaryEntries: List<PlayerSummary>,
    val isLoading: Boolean,
    val errorMessage: String?
) : BaseViewState {
    companion object {
        fun empty(): SummaryViewState {
            return SummaryViewState(
                summaryEntries = emptyList(),
                isLoading = false,
                errorMessage = null
            )
        }
    }
}

