package com.example.ofcapp.data.repository.clubstats

import com.example.ofcapp.demo.DemoTeam
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import com.example.ofcapp.domain.model.clubstats.RecentPlayerMatchStatsResult
import com.example.ofcapp.domain.model.clubstats.mergeRecentPlayerMatchStats
import com.example.ofcapp.domain.repository.ClubStatsRepository
import com.example.ofcapp.domain.repository.PlayerMatchHistoryRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

class FallbackPlayerMatchHistoryRepository(
    private val archiveRepository: PlayerMatchHistoryRepository,
    private val clubStatsRepository: ClubStatsRepository,
) : PlayerMatchHistoryRepository {
    override suspend fun loadRecentMatches(playerName: String): RecentPlayerMatchStatsResult {
        val archive = if (DemoTeam.isSession) {
            RecentPlayerMatchStatsResult(emptyList(), emptyList())
        } else {
            archiveRepository.loadRecentMatches(playerName)
        }
        if (archive.matches.isNotEmpty()) return archive

        return coroutineScope {
            val results = ProClubMatchType.entries.map { type ->
                async { clubStatsRepository.loadRecentResults(type, maxResults = 10) }
            }.awaitAll()
            RecentPlayerMatchStatsResult(
                matches = mergeRecentPlayerMatchStats(playerName, results.flatMap { it.getOrNull().orEmpty() }),
                errors = archive.errors + results.mapNotNull { it.exceptionOrNull()?.let { error -> error.message ?: error.toString() } },
            )
        }
    }
}
