package com.example.clubsrating.feature.clubstats.presentation.search

import com.example.clubsrating.base.BaseEvent
import com.example.clubsrating.config.ClubDefinition

sealed interface ClubSearchEvent : BaseEvent {
    data class UpdateQuery(val query: String) : ClubSearchEvent
    data object Retry : ClubSearchEvent
    data object Refresh : ClubSearchEvent
    data object LoadHistory : ClubSearchEvent
    data object ClearHistory : ClubSearchEvent
    data class ViewClub(val club: ClubDefinition) : ClubSearchEvent
    data class ToggleFavorite(val club: ClubDefinition) : ClubSearchEvent
    data class SetMatchNotifications(val club: ClubDefinition, val enabled: Boolean) : ClubSearchEvent
    data object DismissNotificationPrompt : ClubSearchEvent
    data object RetryMatchNotifications : ClubSearchEvent
    data class LoadClubSummary(val club: ClubDefinition, val retry: Boolean = false) : ClubSearchEvent
    data object OpenComparison : ClubSearchEvent
    data object CloseComparison : ClubSearchEvent
    data class ToggleComparisonClub(val club: ClubDefinition) : ClubSearchEvent
    data object StartComparison : ClubSearchEvent
    data class RetryComparisonClub(val club: ClubDefinition) : ClubSearchEvent
    data object EditComparison : ClubSearchEvent
}
