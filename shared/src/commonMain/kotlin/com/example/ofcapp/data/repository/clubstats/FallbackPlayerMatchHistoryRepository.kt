package com.example.ofcapp.data.repository.clubstats

import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.demo.DemoTeam
import com.example.ofcapp.domain.model.clubstats.ClubMatchResult
import com.example.ofcapp.domain.model.clubstats.ProClubMatchType
import com.example.ofcapp.domain.model.clubstats.RecentPlayerMatchStats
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
        if (archive.matches.size >= EA_RATING_MATCH_COUNT && archive.matches.take(EA_RATING_MATCH_COUNT).all { it.eaRating != null }) {
            return archive
        }

        val recentEaMatches = loadFromClubStats(playerName, archive.errors) { type ->
            clubStatsRepository.loadRecentResults(type, maxResults = MAX_RECENT_MATCHES)
        }
        return recentEaMatches.copy(matches = mergeArchiveWithRecentMatches(archive.matches, recentEaMatches.matches))
    }

    override suspend fun loadRecentMatches(
        club: ClubDefinition,
        playerName: String,
    ): RecentPlayerMatchStatsResult = if (club == ActiveClub.current) {
        loadRecentMatches(playerName)
    } else {
        loadFromClubStats(playerName) { type ->
            clubStatsRepository.loadRecentResults(club, type, maxResults = 10)
        }
    }

    private suspend fun loadFromClubStats(
        playerName: String,
        previousErrors: List<String> = emptyList(),
        loadResults: suspend (ProClubMatchType) -> Result<List<ClubMatchResult>>,
    ): RecentPlayerMatchStatsResult = coroutineScope {
        val results = ProClubMatchType.entries.map { type ->
            async { loadResults(type) }
        }.awaitAll()
        RecentPlayerMatchStatsResult(
            matches = mergeRecentPlayerMatchStats(playerName, results.flatMap { it.getOrNull().orEmpty() }),
            errors = previousErrors + results.mapNotNull { it.exceptionOrNull()?.let { error -> error.message ?: error.toString() } },
        )
    }

    private fun mergeArchiveWithRecentMatches(
        archivedMatches: List<RecentPlayerMatchStats>,
        recentMatches: List<RecentPlayerMatchStats>,
    ): List<RecentPlayerMatchStats> {
        val mergedMatches = mutableListOf<RecentPlayerMatchStats>()
        (archivedMatches + recentMatches)
            .sortedByDescending { it.playedAt }
            .forEach { candidate ->
                val duplicateIndex = candidate.playedAt?.let { playedAt ->
                    mergedMatches.indexOfFirst { it.playedAt == playedAt }
                } ?: -1
                if (duplicateIndex == -1) {
                    mergedMatches += candidate
                } else {
                    val existing = mergedMatches[duplicateIndex]
                    mergedMatches[duplicateIndex] = existing.copy(
                        goals = existing.goals ?: candidate.goals,
                        assists = existing.assists ?: candidate.assists,
                        passSuccessRate = existing.passSuccessRate ?: candidate.passSuccessRate,
                        eaRating = existing.eaRating ?: candidate.eaRating,
                    )
                }
            }
        return mergedMatches.take(MAX_RECENT_MATCHES)
    }

    private companion object {
        const val EA_RATING_MATCH_COUNT = 10
        const val MAX_RECENT_MATCHES = 10
    }
}
