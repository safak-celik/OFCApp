package com.example.ofcapp.data.repository.clubstats

import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.domain.model.clubstats.ClubMatchResult
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import com.example.ofcapp.domain.model.clubstats.RecentPlayerMatchStatsResult
import com.example.ofcapp.domain.model.clubstats.mergeRecentPlayerMatchStats
import com.example.ofcapp.domain.repository.ClubStatsRepository
import com.example.ofcapp.domain.repository.PlayerMatchHistoryRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

class EaPlayerMatchHistoryRepository(private val clubStatsRepository: ClubStatsRepository) : PlayerMatchHistoryRepository {
    override suspend fun loadRecentMatches(playerName: String): RecentPlayerMatchStatsResult = loadFromClubStats(playerName) { type ->
        clubStatsRepository.loadRecentResults(type, maxResults = MAX_MATCHES_TO_SCAN_PER_TYPE)
    }

    override suspend fun loadRecentMatches(
        club: ClubDefinition,
        playerName: String,
    ): RecentPlayerMatchStatsResult = loadFromClubStats(playerName) { type ->
        clubStatsRepository.loadRecentResults(club, type, maxResults = MAX_MATCHES_TO_SCAN_PER_TYPE)
    }

    private suspend fun loadFromClubStats(
        playerName: String,
        loadResults: suspend (ProClubMatchType) -> Result<List<ClubMatchResult>>,
    ): RecentPlayerMatchStatsResult = coroutineScope {
        val results = ProClubMatchType.entries.map { type ->
            async { loadResults(type) }
        }.awaitAll()
        RecentPlayerMatchStatsResult(
            matches = mergeRecentPlayerMatchStats(playerName, results.flatMap { it.getOrNull().orEmpty() }),
            errors = results.mapNotNull { it.exceptionOrNull()?.let { error -> error.message ?: error.toString() } },
        )
    }

    private companion object {
        const val MAX_MATCHES_TO_SCAN_PER_TYPE = 50
    }
}
