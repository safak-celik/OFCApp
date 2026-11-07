package com.example.ofcapp.domain.repository

interface FavoriteMatchSubscriptionsRepository {
    suspend fun synchronize(): Result<Unit>
}
