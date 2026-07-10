package com.example.ofcapp.domain.usecase.config

import com.example.ofcapp.domain.model.config.DynamicClubConfig
import com.example.ofcapp.domain.repository.AppConfigRepository

class CheckAppStatusUseCase(private val repository: AppConfigRepository) {
    suspend operator fun invoke(): Result<Boolean> = repository.checkAppStatus()
}

class LoadDynamicClubConfigUseCase(private val repository: AppConfigRepository) {
    suspend operator fun invoke(forceRefresh: Boolean = false): Result<DynamicClubConfig> = repository.loadDynamicClubConfig(forceRefresh)
}
