package com.example.clubsrating.domain.model.config

data class DomainClubDefinition(val key: String, val eaClubId: String, val platform: String, val displayName: String)

data class DynamicClubConfig(val clubs: List<DomainClubDefinition>, val blockedClubKeys: Set<String>)
