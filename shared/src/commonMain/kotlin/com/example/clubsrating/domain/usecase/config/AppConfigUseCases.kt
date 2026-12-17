package com.example.clubsrating.domain.usecase.config

import com.example.clubsrating.domain.model.config.DynamicClubConfig
import com.example.clubsrating.domain.model.config.isAppVersionBelow
import com.example.clubsrating.domain.repository.AppConfigRepository

class CheckAppStatusUseCase(private val repository: AppConfigRepository) {
    suspend operator fun invoke(): Result<Boolean> = repository.checkAppStatus()
}

/** Tells whether the installed app is older than the minimum version set in the remote config for this platform. */
class CheckForceUpdateUseCase(private val repository: AppConfigRepository, private val installedVersion: String) {
    suspend operator fun invoke(): Result<Boolean> = repository.loadMinimumAppVersion().map { minimum ->
        isAppVersionBelow(installed = installedVersion, minimum = minimum)
    }
}

class LoadDynamicClubConfigUseCase(private val repository: AppConfigRepository) {
    suspend operator fun invoke(forceRefresh: Boolean = false): Result<DynamicClubConfig> = repository.loadDynamicClubConfig(forceRefresh)
}
