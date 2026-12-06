package com.example.ofcapp.feature.clubstats.domain.repository

interface FavoriteMatchSubscriptionsRepository {
    suspend fun synchronize(): Result<Unit>
}
