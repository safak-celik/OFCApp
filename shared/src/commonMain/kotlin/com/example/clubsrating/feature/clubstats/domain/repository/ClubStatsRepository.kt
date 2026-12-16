package com.example.clubsrating.feature.clubstats.domain.repository

import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.domain.model.config.DomainClubDefinition
import com.example.clubsrating.feature.clubstats.domain.model.CachedClubResults
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchResult
import com.example.clubsrating.feature.clubstats.domain.model.ClubPlayerStats
import com.example.clubsrating.feature.clubstats.domain.model.ClubSearchSummary
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType

interface ClubStatsRepository {
    suspend fun loadStats(): Result<ClubStats>

    suspend fun loadStats(
        club: ClubDefinition,
        matchType: ProClubMatchType = ProClubMatchType.LEAGUE,
    ): Result<ClubStats>

    suspend fun searchClubs(query: String): Result<List<DomainClubDefinition>>

    suspend fun loadClubSummary(club: ClubDefinition): Result<ClubSearchSummary>

    suspend fun loadRecentResults(
        matchType: ProClubMatchType = ProClubMatchType.LEAGUE,
        maxResults: Int = 10,
    ): Result<List<ClubMatchResult>>

    suspend fun loadRecentResults(
        club: ClubDefinition,
        matchType: ProClubMatchType = ProClubMatchType.LEAGUE,
        maxResults: Int = 10,
    ): Result<List<ClubMatchResult>>

    suspend fun loadRecentResultsWithFallback(
        matchType: ProClubMatchType = ProClubMatchType.LEAGUE,
        maxResults: Int = 10,
    ): Result<CachedClubResults> = loadRecentResults(matchType, maxResults).map { CachedClubResults(it) }

    suspend fun loadRecentResultsWithFallback(
        club: ClubDefinition,
        matchType: ProClubMatchType = ProClubMatchType.LEAGUE,
        maxResults: Int = 10,
    ): Result<CachedClubResults> = loadRecentResults(club, matchType, maxResults).map { CachedClubResults(it) }

    suspend fun loadPlayerNames(): Result<List<String>>

    suspend fun loadPlayerNames(club: ClubDefinition): Result<List<String>>

    suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats>
}
