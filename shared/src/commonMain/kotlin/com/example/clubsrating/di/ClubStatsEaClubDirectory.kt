package com.example.clubsrating.di

import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.feature.clubstats.domain.usecase.LoadClubPlayerNamesUseCase
import com.example.clubsrating.feature.clubstats.domain.usecase.SearchClubsUseCase
import com.example.clubsrating.feature.team.domain.registration.EaClub
import com.example.clubsrating.feature.team.domain.registration.EaClubDirectory

/**
 * Composition-root adapter: the team feature only knows [EaClubDirectory], so it gets no direct
 * dependency on the clubstats feature that owns the EA search.
 */
internal class ClubStatsEaClubDirectory(private val searchClubs: SearchClubsUseCase, private val loadPlayerNames: LoadClubPlayerNamesUseCase) :
    EaClubDirectory {
    override suspend fun search(query: String): Result<List<EaClub>> = searchClubs(query).map { clubs ->
        clubs.map { EaClub(eaClubId = it.eaClubId, platform = it.platform, name = it.displayName) }
    }

    override suspend fun playerNames(club: EaClub): Result<List<String>> = loadPlayerNames(
        ClubDefinition(
            key = ClubDefinition.eaSearchKey(club.platform, club.eaClubId),
            eaClubId = club.eaClubId,
            platform = club.platform,
            displayName = club.name,
        ),
    )
}
