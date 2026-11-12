package com.example.ofcapp.domain.repository

import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.domain.model.clubstats.CachedClubResults
import com.example.ofcapp.domain.model.clubstats.ClubMatchResult
import com.example.ofcapp.domain.model.clubstats.ClubPlayerStats
import com.example.ofcapp.domain.model.clubstats.ClubStats
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import com.example.ofcapp.domain.model.config.DomainClubDefinition

interface ClubStatsRepository {
    suspend fun loadStats(): Result<ClubStats>

    suspend fun loadStats(
        club: ClubDefinition,
        matchType: ProClubMatchType = ProClubMatchType.LEAGUE,
    ): Result<ClubStats>

    suspend fun searchClubs(query: String): Result<List<DomainClubDefinition>>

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
