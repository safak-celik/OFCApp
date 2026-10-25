package com.example.ofcapp.presentation.settings.hostpasswordoverview

import com.example.ofcapp.base.BaseViewState

data class HostPasswordOverviewPasswordItem(val playerName: String, val password: String, val isManual: Boolean)

data class HostPasswordOverviewViewState(
    val playerPasswords: List<HostPasswordOverviewPasswordItem>,
    val filteredPlayerPasswords: List<HostPasswordOverviewPasswordItem>,
    val copiedPlayerName: String?,
    val searchQuery: String,
    val lastSyncLabel: String,
    val playerCount: Int,
    val isLoading: Boolean,
    val isRefreshing: Boolean,
    val refreshError: String? = null,
) : BaseViewState {
    companion object {
        fun empty(): HostPasswordOverviewViewState = HostPasswordOverviewViewState(
            playerPasswords = emptyList(),
            filteredPlayerPasswords = emptyList(),
            copiedPlayerName = null,
            searchQuery = "",
            lastSyncLabel = "Letzte Aktualisierung: Unbekannt",
            playerCount = 0,
            isLoading = true,
            isRefreshing = false,
        )
    }
}
