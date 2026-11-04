package com.example.ofcapp.data.repository.registerteam

import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.domain.model.config.DomainClubDefinition
import com.example.ofcapp.domain.repository.TeamRegistrationSuccessHandler

class TeamRegistrationSuccessHandlerAdapter : TeamRegistrationSuccessHandler {
    override fun onRegistrationSucceeded(
        club: DomainClubDefinition,
        hostPlayers: List<String>,
    ) {
        ActiveClub.setCurrent(
            ClubDefinition(
                key = club.key,
                eaClubId = club.eaClubId,
                platform = club.platform,
                displayName = club.displayName,
            ),
        )
        PlayerDirectory.registerHostPlayersForClub(club.key, hostPlayers)
    }
}
