package com.example.ofcapp.domain.repository

import com.example.ofcapp.domain.model.config.DomainClubDefinition

interface TeamRegistrationRepository {
    suspend fun registerTeam(
        club: DomainClubDefinition,
        players: List<String>,
        hostPlayers: Set<String>,
        email: String,
    ): Result<Unit>
}
