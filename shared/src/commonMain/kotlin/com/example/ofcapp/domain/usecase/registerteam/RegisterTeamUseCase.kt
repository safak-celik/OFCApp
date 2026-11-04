package com.example.ofcapp.domain.usecase.registerteam

import com.example.ofcapp.domain.model.config.DomainClubDefinition
import com.example.ofcapp.domain.repository.TeamRegistrationRepository
import com.example.ofcapp.domain.repository.TeamRegistrationSuccessHandler

class RegisterTeamUseCase(private val repository: TeamRegistrationRepository, private val successHandler: TeamRegistrationSuccessHandler) {
    suspend operator fun invoke(
        club: DomainClubDefinition,
        players: List<String>,
        hostPlayers: Set<String>,
        email: String,
    ): Result<Unit> = repository.registerTeam(club, players, hostPlayers, email).onSuccess {
        successHandler.onRegistrationSucceeded(club, hostPlayers.toList())
    }
}
