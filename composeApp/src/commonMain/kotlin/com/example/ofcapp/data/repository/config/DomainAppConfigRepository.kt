package com.example.ofcapp.data.repository.config

import com.example.ofcapp.domain.model.config.DomainClubDefinition
import com.example.ofcapp.domain.model.config.DynamicClubConfig
import com.example.ofcapp.domain.repository.AppConfigRepository
import com.example.ofcapp.config.AppConfigService as LegacyAppConfigService
import com.example.ofcapp.config.DynamicClubConfig as LegacyDynamicClubConfig

class DomainAppConfigRepository(private val legacyService: LegacyAppConfigService) : AppConfigRepository {
    override suspend fun checkAppStatus(): Result<Boolean> = legacyService.checkAppStatus()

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
    hostPlayersByClub = hostPlayersByClub,
    passwordOverridesByClub = passwordOverridesByClub,
    blockedClubKeys = blockedClubKeys,
)
