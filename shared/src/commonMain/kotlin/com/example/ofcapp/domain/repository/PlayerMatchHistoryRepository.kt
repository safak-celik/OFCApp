package com.example.ofcapp.domain.repository

import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.domain.model.clubstats.RecentPlayerMatchStatsResult

fun interface PlayerMatchHistoryRepository {
    suspend fun loadRecentMatches(playerName: String): RecentPlayerMatchStatsResult

    suspend fun loadRecentMatches(
        club: ClubDefinition,
        playerName: String,
    ): RecentPlayerMatchStatsResult = loadRecentMatches(playerName)
}
