package com.example.clubsrating.feature.clubstats.domain.repository

import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.feature.clubstats.domain.model.FavoriteMatchSubscription

/**
 * The clubs the signed-in account gets match notifications for. They belong to the account and are shared by all of
 * its devices, so the server is the only place they are stored.
 */
interface FavoriteMatchSubscriptionsRepository {
    suspend fun load(): Result<List<FavoriteMatchSubscription>>

    /** Changes the subscription of [club] only and returns all subscriptions of the account afterwards. */
    suspend fun setEnabled(
        club: ClubDefinition,
        enabled: Boolean,
    ): Result<List<FavoriteMatchSubscription>>
}
