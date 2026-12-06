package com.example.ofcapp.demo

import com.example.ofcapp.config.ActiveClub
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.feature.clubstats.data.repository.ClubSearchSummary
import com.example.ofcapp.feature.clubstats.data.repository.ClubStatsRepository
import com.example.ofcapp.feature.clubstats.domain.model.CachedClubResults
import com.example.ofcapp.feature.clubstats.domain.model.ClubDivision
import com.example.ofcapp.feature.clubstats.domain.model.ClubMatchResult
import com.example.ofcapp.feature.clubstats.domain.model.ClubPlayerCategory
import com.example.ofcapp.feature.clubstats.domain.model.ClubPlayerStats
import com.example.ofcapp.feature.clubstats.domain.model.ClubPlayoffSeason
import com.example.ofcapp.feature.clubstats.domain.model.ClubStats
import com.example.ofcapp.feature.clubstats.domain.model.ProClubMatchType
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

class DemoClubStatsRepository(private val real: ClubStatsRepository) : ClubStatsRepository {
    private val playerStats = DemoTeam.players.mapIndexed { index, player ->
        ClubPlayerStats(player, 50 - index * 2, 22 - index * 3, 5 + index * 2, 89 - index, tackleSuccessRate = 55 + index * 5)
    }

    private fun results(): List<ClubMatchResult> {
        val now = Clock.System.now()
        return listOf(
            ClubMatchResult("demo-match-1", "demo-rival-1", "Riverside FC", 3, 1, now - 1.days),
            ClubMatchResult("demo-match-2", "demo-rival-2", "City Athletic", 2, 2, now - 2.days),
            ClubMatchResult("demo-match-3", "demo-rival-3", "Northside United", 2, 0, now - 4.days),
        )
    }

    private fun stats() = ClubStats(
        clubName = DemoTeam.club.displayName,
        totalMatches = 50,
        wins = 31,
        draws = 9,
        losses = 10,
        goalsScored = 104,
        goalsConceded = 62,
        players = DemoTeam.players,
        playerStats = playerStats,
        playersByCategory = mapOf(
            ClubPlayerCategory.GOALKEEPER to listOf(DemoTeam.players[5]),
            ClubPlayerCategory.DEFENDER to listOf(DemoTeam.players[4]),
            ClubPlayerCategory.MIDFIELDER to DemoTeam.players.subList(2, 4),
            ClubPlayerCategory.STRIKER to DemoTeam.players.take(2),
        ),
        recentResults = results(),
        currentDivision = ClubDivision.DIVISION_1,
        bestDivision = ClubDivision.ELITE,
        playoffSeasons = listOf(ClubPlayoffSeason("1", ClubDivision.ELITE)),
    )

    private fun demoOrUnavailable(club: ClubDefinition): Result<ClubStats> = if (DemoTeam.isClub(club.key)) {
        Result.success(stats())
    } else {
        Result.failure(IllegalStateException("Diese Mannschaft ist im Test-Team offline nicht verfügbar."))
    }

    override suspend fun loadStats(
        club: ClubDefinition,
        matchType: ProClubMatchType,
    ): Result<ClubStats> = if (DemoTeam.isSession || DemoTeam.isClub(club.key)) demoOrUnavailable(club) else real.loadStats(club, matchType)

    override suspend fun searchClubs(query: String): Result<List<ClubDefinition>> = if (DemoTeam.isSession) {
        Result.success(listOf(DemoTeam.club).filter { it.displayName.contains(query.trim(), ignoreCase = true) })
    } else {
        real.searchClubs(query)
    }

    override suspend fun loadClubSummary(club: ClubDefinition): Result<ClubSearchSummary> = if (DemoTeam.isClub(club.key)) {
        Result.success(ClubSearchSummary(ClubDivision.DIVISION_1, ClubDivision.ELITE, 62, totalMatches = stats().totalMatches))
    } else if (DemoTeam.isSession) {
        Result.failure(IllegalStateException("Diese Mannschaft ist offline nicht verfügbar."))
    } else {
        real.loadClubSummary(club)
    }

    override suspend fun loadRecentResults(
        club: ClubDefinition,
        matchType: ProClubMatchType,
        maxResults: Int,
    ): Result<List<ClubMatchResult>> = if (DemoTeam.isClub(club.key)) {
        runCatching {
            require(maxResults > 0) { "Die Anzahl der Spiele muss groesser als 0 sein." }
            results().take(maxResults)
        }
    } else if (DemoTeam.isSession) {
        Result.failure(IllegalStateException("Diese Mannschaft ist offline nicht verfügbar."))
    } else {
        real.loadRecentResults(club, matchType, maxResults)
    }

    override suspend fun loadRecentResultsWithFallback(
        club: ClubDefinition,
        matchType: ProClubMatchType,
        maxResults: Int,
    ): Result<CachedClubResults> = if (DemoTeam.isSession || DemoTeam.isClub(club.key)) {
        loadRecentResults(club, matchType, maxResults).map { CachedClubResults(it) }
    } else {
        real.loadRecentResultsWithFallback(club, matchType, maxResults)
    }

    override suspend fun loadPlayerNames(): Result<List<String>> = loadPlayerNames(ActiveClub.current)

    override suspend fun loadPlayerNames(club: ClubDefinition): Result<List<String>> = if (DemoTeam.isClub(club.key)) {
        Result.success(DemoTeam.players)
    } else if (DemoTeam.isSession) {
        Result.failure(IllegalStateException("Diese Mannschaft ist offline nicht verfügbar."))
    } else {
        real.loadPlayerNames(club)
    }

    override suspend fun loadPlayerStats(playerName: String): Result<ClubPlayerStats> = if (DemoTeam.isSession) {
        playerStats.firstOrNull { it.playerName.equals(playerName, ignoreCase = true) }
            ?.let { Result.success(it) } ?: Result.failure(IllegalArgumentException("Spieler nicht gefunden."))
    } else {
        real.loadPlayerStats(playerName)
    }
}
