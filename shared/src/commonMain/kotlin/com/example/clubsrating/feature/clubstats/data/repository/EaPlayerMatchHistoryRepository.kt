package com.example.clubsrating.feature.clubstats.data.repository

import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.core.error.toAppError
import com.example.clubsrating.feature.clubstats.domain.model.CachedClubResults
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType
import com.example.clubsrating.feature.clubstats.domain.model.RecentPlayerMatchStatsResult
import com.example.clubsrating.feature.clubstats.domain.model.mergeRecentPlayerMatchStats
import com.example.clubsrating.feature.clubstats.domain.repository.ClubStatsRepository
import com.example.clubsrating.feature.clubstats.domain.repository.PlayerMatchHistoryRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

class EaPlayerMatchHistoryRepository(private val clubStatsRepository: ClubStatsRepository) : PlayerMatchHistoryRepository {
    override suspend fun loadRecentMatches(playerName: String): RecentPlayerMatchStatsResult = loadFromClubStats(playerName) { type ->
        clubStatsRepository.loadRecentResultsWithFallback(type, maxResults = MAX_MATCHES_TO_SCAN_PER_TYPE)
    }

    override suspend fun loadRecentMatches(
        club: ClubDefinition,
        playerName: String,
    ): RecentPlayerMatchStatsResult = loadFromClubStats(playerName) { type ->
        clubStatsRepository.loadRecentResultsWithFallback(club, type, maxResults = MAX_MATCHES_TO_SCAN_PER_TYPE)
    }

    private suspend fun loadFromClubStats(
        playerName: String,
        loadResults: suspend (ProClubMatchType) -> Result<CachedClubResults>,
    ): RecentPlayerMatchStatsResult = coroutineScope {
        val results = ProClubMatchType.entries.map { type ->
            async { loadResults(type) }
        }.awaitAll()
        RecentPlayerMatchStatsResult(
            matches = mergeRecentPlayerMatchStats(playerName, results.flatMap { it.getOrNull()?.results.orEmpty() }),
            errors = results.mapNotNull { it.exceptionOrNull()?.let { error -> error.message ?: error.toString() } },
            failure = results.firstNotNullOfOrNull { it.exceptionOrNull()?.toAppError() },
            staleSince = results.mapNotNull { it.getOrNull()?.staleSince }.minOrNull(),
        )
    }

    private companion object {
        const val MAX_MATCHES_TO_SCAN_PER_TYPE = 50
    }
}
