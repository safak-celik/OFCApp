package com.example.ofcapp.domain.model.config

data class DomainClubDefinition(val key: String, val eaClubId: String, val platform: String, val displayName: String)

data class DynamicClubConfig(
    val clubs: List<DomainClubDefinition>,
    val hostPlayersByClub: Map<String, List<String>>,
    val passwordOverridesByClub: Map<String, Map<String, String>>,
    val blockedClubKeys: Set<String>,
)
