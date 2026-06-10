package com.example.ofcapp.screens.settings.hostpasswordoverview

import com.example.ofcapp.base.BaseViewState

data class HostPasswordOverviewPasswordItem(val playerName: String, val password: String, val isManual: Boolean)

data class HostPasswordOverviewViewState(
    val playerPasswords: List<HostPasswordOverviewPasswordItem>,
    val copiedPlayerName: String?,
    val lastSyncLabel: String,
    val playerCount: Int,
    val isLoading: Boolean,
    val isRefreshing: Boolean,
) : BaseViewState {
    companion object {
        fun empty(): HostPasswordOverviewViewState = HostPasswordOverviewViewState(
            playerPasswords = emptyList(),
            copiedPlayerName = null,
            lastSyncLabel = "Letzte Aktualisierung: Unbekannt",
            playerCount = 0,
            isLoading = true,
            isRefreshing = false,
        )
    }
}
