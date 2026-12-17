package com.example.clubsrating.domain.repository

import com.example.clubsrating.domain.model.config.DynamicClubConfig

interface AppConfigRepository {
    suspend fun checkAppStatus(): Result<Boolean>

    /** Lowest app version allowed on this platform; blank when no update is required. */
    suspend fun loadMinimumAppVersion(): Result<String>

    suspend fun loadDynamicClubConfig(forceRefresh: Boolean = false): Result<DynamicClubConfig>
}
