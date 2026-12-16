package com.example.clubsrating.feature.clubstats.domain.repository

import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.feature.clubstats.domain.model.FavoriteMatchSubscription

interface RecentClubsRepository {
    fun loadMatchSubscriptions(): Result<List<FavoriteMatchSubscription>>

    fun setMatchNotifications(
        club: ClubDefinition,
        enabled: Boolean,
    ): Result<List<FavoriteMatchSubscription>>

    fun load(): Result<List<ClubDefinition>>

    fun loadFavorites(): Result<List<ClubDefinition>>

    fun record(club: ClubDefinition): Result<List<ClubDefinition>>

    fun toggleFavorite(club: ClubDefinition): Result<List<ClubDefinition>>

    fun clear(): Result<Unit>

    companion object {
        const val FAVORITES_LIMIT = 5
        const val MATCH_NOTIFICATIONS_LIMIT = 2
        const val HISTORY_LIMIT = 5
    }
}
