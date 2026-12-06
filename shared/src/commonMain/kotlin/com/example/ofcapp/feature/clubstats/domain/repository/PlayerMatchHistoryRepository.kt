package com.example.ofcapp.feature.clubstats.domain.repository

import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.feature.clubstats.domain.model.RecentPlayerMatchStatsResult

fun interface PlayerMatchHistoryRepository {
    suspend fun loadRecentMatches(playerName: String): RecentPlayerMatchStatsResult

    suspend fun loadRecentMatches(
        club: ClubDefinition,
        playerName: String,
    ): RecentPlayerMatchStatsResult = loadRecentMatches(playerName)
}
