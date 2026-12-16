package com.example.clubsrating.feature.clubstats.data.repository

import com.example.clubsrating.config.ActiveClub
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.domain.model.config.DomainClubDefinition
import com.example.clubsrating.feature.clubstats.domain.model.CachedClubResults
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchResult
import com.example.clubsrating.feature.clubstats.domain.model.ClubPlayerStats
import com.example.clubsrating.feature.clubstats.domain.model.ClubSearchSummary
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType
import com.example.clubsrating.feature.clubstats.domain.repository.ClubStatsRepository

class ClubStatsRepositoryAdapter(private val dataSource: ClubStatsDataSource) : ClubStatsRepository {
    override suspend fun loadStats(): Result<ClubStats> = dataSource.loadStats()

    override suspend fun loadStats(
        club: ClubDefinition,
        matchType: ProClubMatchType,
    ): Result<ClubStats> = dataSource.loadStats(club, matchType)

    override suspend fun searchClubs(query: String): Result<List<DomainClubDefinition>> = dataSource.searchClubs(query).map { clubs ->
        clubs.map { club -> club.toDomain() }
    }

    override suspend fun loadClubSummary(club: ClubDefinition): Result<ClubSearchSummary> = dataSource.loadClubSummary(club)

    override suspend fun loadRecentResults(
        matchType: ProClubMatchType,
        maxResults: Int,
    ): Result<List<ClubMatchResult>> = dataSource.loadRecentResults(matchType, maxResults)

    override suspend fun loadRecentResults(
        club: ClubDefinition,
        matchType: ProClubMatchType,
        maxResults: Int,
    ): Result<List<ClubMatchResult>> = dataSource.loadRecentResults(club, matchType, maxResults)

    override suspend fun loadRecentResultsWithFallback(
        matchType: ProClubMatchType,
        maxResults: Int,
    ): Result<CachedClubResults> = dataSource.loadRecentResultsWithFallback(ActiveClub.current, matchType, maxResults)

    override suspend fun loadRecentResultsWithFallback(
        club: ClubDefinition,
        matchType: ProClubMatchType,
        maxResults: Int,
    ): Result<CachedClubResults> = dataSource.loadRecentResultsWithFallback(club, matchType, maxResults)

    override suspend fun loadPlayerNames(): Result<List<String>> = dataSource.loadPlayerNames()

    override suspend fun loadPlayerNames(club: ClubDefinition): Result<List<String>> = dataSource.loadPlayerNames(club)

    override suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats> = dataSource.loadPlayerStats(playerName)
}

private fun ClubDefinition.toDomain(): DomainClubDefinition = DomainClubDefinition(
    key = key,
    eaClubId = eaClubId,
    platform = platform,
    displayName = displayName,
)
