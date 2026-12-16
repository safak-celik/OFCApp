package com.example.clubsrating.feature.clubstats.domain.usecase

import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.domain.model.config.DomainClubDefinition
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchResult
import com.example.clubsrating.feature.clubstats.domain.model.ClubPlayerStats
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType
import com.example.clubsrating.feature.clubstats.domain.model.RecentPlayerMatchStatsResult
import com.example.clubsrating.feature.clubstats.domain.repository.ClubStatsRepository
import com.example.clubsrating.feature.clubstats.domain.repository.PlayerMatchHistoryRepository

class LoadClubStatsUseCase(private val repository: ClubStatsRepository) {
    suspend operator fun invoke(): Result<ClubStats> = repository.loadStats()

    suspend operator fun invoke(
        club: ClubDefinition,
        matchType: ProClubMatchType = ProClubMatchType.LEAGUE,
    ): Result<ClubStats> = repository.loadStats(club, matchType)
}

class SearchClubsUseCase(private val repository: ClubStatsRepository) {
    suspend operator fun invoke(query: String): Result<List<DomainClubDefinition>> = repository.searchClubs(query)
}

class LoadClubRecentResultsUseCase(private val repository: ClubStatsRepository) {
    suspend operator fun invoke(matchType: ProClubMatchType = ProClubMatchType.LEAGUE): Result<List<ClubMatchResult>> =
        repository.loadRecentResults(matchType)

    suspend operator fun invoke(
        club: ClubDefinition,
        matchType: ProClubMatchType = ProClubMatchType.LEAGUE,
    ): Result<List<ClubMatchResult>> = repository.loadRecentResults(club, matchType)
}

class LoadClubPlayerNamesUseCase(private val repository: ClubStatsRepository) {
    suspend operator fun invoke(): Result<List<String>> = repository.loadPlayerNames()

    suspend operator fun invoke(club: ClubDefinition): Result<List<String>> = repository.loadPlayerNames(club)
}

class LoadClubPlayerStatsUseCase(private val repository: ClubStatsRepository) {
    suspend operator fun invoke(playerName: String): Result<ClubPlayerStats> = repository.loadPlayerStats(playerName)
}

class LoadRecentPlayerMatchStatsUseCase(private val repository: PlayerMatchHistoryRepository) {
    suspend operator fun invoke(playerName: String): RecentPlayerMatchStatsResult = repository.loadRecentMatches(playerName)

    suspend operator fun invoke(
        club: ClubDefinition,
        playerName: String,
    ): RecentPlayerMatchStatsResult = repository.loadRecentMatches(club, playerName)
}
