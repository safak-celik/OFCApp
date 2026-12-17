package com.example.clubsrating.data.repository.config

import com.example.clubsrating.domain.model.config.DomainClubDefinition
import com.example.clubsrating.domain.model.config.DynamicClubConfig
import com.example.clubsrating.domain.repository.AppConfigRepository
import com.example.clubsrating.config.AppConfigService as LegacyAppConfigService
import com.example.clubsrating.config.DynamicClubConfig as LegacyDynamicClubConfig

class DomainAppConfigRepository(private val legacyService: LegacyAppConfigService) : AppConfigRepository {
    override suspend fun checkAppStatus(): Result<Boolean> = legacyService.checkAppStatus()

    override suspend fun loadMinimumAppVersion(): Result<String> = legacyService.loadMinimumAppVersion()

    override suspend fun loadDynamicClubConfig(forceRefresh: Boolean): Result<DynamicClubConfig> =
        legacyService.loadDynamicClubConfig(forceRefresh).map { it.toDomain() }
}

private fun LegacyDynamicClubConfig.toDomain(): DynamicClubConfig = DynamicClubConfig(
    clubs = clubs.map { club ->
        DomainClubDefinition(
            key = club.key,
            eaClubId = club.eaClubId,
            platform = club.platform,
            displayName = club.displayName,
        )
    },
    blockedClubKeys = blockedClubKeys,
)
