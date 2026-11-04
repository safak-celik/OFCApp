package com.example.ofcapp.domain.repository

import com.example.ofcapp.domain.model.config.DomainClubDefinition

interface TeamRegistrationSuccessHandler {
    fun onRegistrationSucceeded(
        club: DomainClubDefinition,
        hostPlayers: List<String>,
    )
}
