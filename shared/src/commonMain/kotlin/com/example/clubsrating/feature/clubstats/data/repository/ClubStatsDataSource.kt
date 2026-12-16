package com.example.clubsrating.feature.clubstats.data.repository

import com.example.clubsrating.config.ActiveClub
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.feature.clubstats.domain.model.CachedClubResults
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchResult
import com.example.clubsrating.feature.clubstats.domain.model.ClubPlayerStats
import com.example.clubsrating.feature.clubstats.domain.model.ClubSearchSummary
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType

interface ClubStatsDataSource {
    suspend fun loadStats(matchType: ProClubMatchType = ProClubMatchType.LEAGUE): Result<ClubStats> = loadStats(ActiveClub.current, matchType)

    suspend fun loadStats(
        club: ClubDefinition,
        matchType: ProClubMatchType = ProClubMatchType.LEAGUE,
    ): Result<ClubStats>

    suspend fun searchClubs(query: String): Result<List<ClubDefinition>>

    suspend fun loadClubSummary(club: ClubDefinition): Result<ClubSearchSummary>

    suspend fun loadRecentResults(
        matchType: ProClubMatchType = ProClubMatchType.LEAGUE,
        maxResults: Int = 5,
    ): Result<List<ClubMatchResult>> = loadRecentResults(ActiveClub.current, matchType, maxResults)

    suspend fun loadRecentResults(
        club: ClubDefinition,
        matchType: ProClubMatchType = ProClubMatchType.LEAGUE,
        maxResults: Int = 5,
    ): Result<List<ClubMatchResult>>

    suspend fun loadRecentResultsWithFallback(
        club: ClubDefinition,
        matchType: ProClubMatchType = ProClubMatchType.LEAGUE,
        maxResults: Int = 5,
    ): Result<CachedClubResults> = loadRecentResults(club, matchType, maxResults).map { CachedClubResults(it) }

    suspend fun loadPlayerNames(): Result<List<String>>

    suspend fun loadPlayerNames(club: ClubDefinition): Result<List<String>>

    suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats>
}
