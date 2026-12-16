package com.example.clubsrating.domain.repository

import com.example.clubsrating.domain.model.config.DynamicClubConfig

interface AppConfigRepository {
    suspend fun checkAppStatus(): Result<Boolean>

    suspend fun loadDynamicClubConfig(forceRefresh: Boolean = false): Result<DynamicClubConfig>
}
