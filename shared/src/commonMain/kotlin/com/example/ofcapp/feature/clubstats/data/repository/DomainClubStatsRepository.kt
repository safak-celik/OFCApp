package com.example.ofcapp.feature.clubstats.data.repository

import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.domain.model.config.DomainClubDefinition
import com.example.ofcapp.feature.clubstats.domain.model.CachedClubResults
import com.example.ofcapp.feature.clubstats.domain.model.ClubMatchResult
import com.example.ofcapp.feature.clubstats.domain.model.ClubPlayerStats
import com.example.ofcapp.feature.clubstats.domain.model.ClubStats
import com.example.ofcapp.feature.clubstats.domain.model.ProClubMatchType
import com.example.ofcapp.feature.clubstats.domain.repository.ClubStatsRepository

class DomainClubStatsRepository(private val repository: com.example.ofcapp.feature.clubstats.data.repository.ClubStatsRepository) :
    ClubStatsRepository {
    override suspend fun loadStats(): Result<ClubStats> = repository.loadStats()

    override suspend fun loadStats(
        club: ClubDefinition,
        matchType: ProClubMatchType,
    ): Result<ClubStats> = repository.loadStats(club, matchType)

    override suspend fun searchClubs(query: String): Result<List<DomainClubDefinition>> = repository.searchClubs(query).map { clubs ->
        clubs.map { club -> club.toDomain() }
    }

    override suspend fun loadRecentResults(
        matchType: ProClubMatchType,
        maxResults: Int,
    ): Result<List<ClubMatchResult>> = repository.loadRecentResults(matchType, maxResults)

    override suspend fun loadRecentResults(
        club: ClubDefinition,
        matchType: ProClubMatchType,
        maxResults: Int,
    ): Result<List<ClubMatchResult>> = repository.loadRecentResults(club, matchType, maxResults)

    override suspend fun loadRecentResultsWithFallback(
        matchType: ProClubMatchType,
        maxResults: Int,
    ): Result<CachedClubResults> = repository.loadRecentResultsWithFallback(ActiveClub.current, matchType, maxResults)

    override suspend fun loadRecentResultsWithFallback(
        club: ClubDefinition,
        matchType: ProClubMatchType,
        maxResults: Int,
    ): Result<CachedClubResults> = repository.loadRecentResultsWithFallback(club, matchType, maxResults)

    override suspend fun loadPlayerNames(): Result<List<String>> = repository.loadPlayerNames()

    override suspend fun loadPlayerNames(club: ClubDefinition): Result<List<String>> = repository.loadPlayerNames(club)

    override suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats> = repository.loadPlayerStats(playerName)
}

private fun ClubDefinition.toDomain(): DomainClubDefinition = DomainClubDefinition(
    key = key,
    eaClubId = eaClubId,
    platform = platform,
    displayName = displayName,
)
