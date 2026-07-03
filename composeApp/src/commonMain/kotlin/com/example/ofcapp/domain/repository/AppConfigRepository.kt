package com.example.ofcapp.domain.repository

import com.example.ofcapp.domain.model.config.DynamicClubConfig

interface AppConfigRepository {
    suspend fun checkAppStatus(clubKey: String): Result<Boolean>

    suspend fun loadDynamicClubConfig(forceRefresh: Boolean = false): Result<DynamicClubConfig>
}
