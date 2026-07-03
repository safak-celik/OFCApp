package com.example.ofcapp.domain.usecase.config

import com.example.ofcapp.domain.model.config.DynamicClubConfig
import com.example.ofcapp.domain.repository.AppConfigRepository

class CheckAppStatusUseCase(private val repository: AppConfigRepository) {
    suspend operator fun invoke(clubKey: String): Result<Boolean> = repository.checkAppStatus(clubKey)
}

class LoadDynamicClubConfigUseCase(private val repository: AppConfigRepository) {
    suspend operator fun invoke(forceRefresh: Boolean = false): Result<DynamicClubConfig> =
        repository.loadDynamicClubConfig(forceRefresh)
}
