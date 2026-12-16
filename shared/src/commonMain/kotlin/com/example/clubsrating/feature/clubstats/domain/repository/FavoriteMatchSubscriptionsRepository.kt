package com.example.clubsrating.feature.clubstats.domain.repository

interface FavoriteMatchSubscriptionsRepository {
    suspend fun synchronize(): Result<Unit>
}
