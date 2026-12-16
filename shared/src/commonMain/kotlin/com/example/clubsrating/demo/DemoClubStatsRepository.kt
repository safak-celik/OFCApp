package com.example.clubsrating.demo

import com.example.clubsrating.config.ActiveClub
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.feature.clubstats.data.repository.ClubStatsDataSource
import com.example.clubsrating.feature.clubstats.domain.model.CachedClubResults
import com.example.clubsrating.feature.clubstats.domain.model.ClubDivision
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchDetails
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchPlayerStats
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchResult
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchTeamStats
import com.example.clubsrating.feature.clubstats.domain.model.ClubPlayerCategory
import com.example.clubsrating.feature.clubstats.domain.model.ClubPlayerStats
import com.example.clubsrating.feature.clubstats.domain.model.ClubPlayoffSeason
import com.example.clubsrating.feature.clubstats.domain.model.ClubSearchSummary
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import com.example.clubsrating.feature.clubstats.domain.model.ProClubMatchType
import com.example.clubsrating.feature.clubstats.domain.model.winRatePercent
import kotlin.time.Clock
import kotlin.time.Duration.Companion.days

class DemoClubStatsRepository(private val real: ClubStatsDataSource) : ClubStatsDataSource {
    private val playerStats = playerStatsFor(DemoTeam.players, totalMatches = 50)

    private fun playerStatsFor(
        players: List<String>,
        totalMatches: Int,
    ): List<ClubPlayerStats> = players.mapIndexed { index, player ->
        ClubPlayerStats(
            playerName = player,
            matches = totalMatches - index % 5,
            goals = (20 - index * 2).coerceAtLeast(0),
            assists = (12 - index).coerceAtLeast(0),
            passSuccessRate = 76 + (index * 3 % 20),
            tackleSuccessRate = 52 + (index * 5 % 42),
        )
    }

    private fun playersByCategory(players: List<String>): Map<ClubPlayerCategory, List<String>> {
        val outfieldPlayers = players.drop(2).dropLast(1)
        val defenderCount = outfieldPlayers.size / 2
        return mapOf(
            ClubPlayerCategory.GOALKEEPER to players.takeLast(1),
            ClubPlayerCategory.DEFENDER to outfieldPlayers.takeLast(defenderCount),
            ClubPlayerCategory.MIDFIELDER to outfieldPlayers.dropLast(defenderCount),
            ClubPlayerCategory.STRIKER to players.take(2),
        )
    }

    private fun playerPosition(
        player: String,
        categories: Map<ClubPlayerCategory, List<String>>,
    ): String = when {
        player in categories.getValue(ClubPlayerCategory.GOALKEEPER) -> "goalkeeper"
        player in categories.getValue(ClubPlayerCategory.DEFENDER) -> "defender"
        player in categories.getValue(ClubPlayerCategory.MIDFIELDER) -> "midfielder"
        else -> "forward"
    }

    private fun matchPlayers(
        players: List<String>,
        matchIndex: Int,
        goals: Int,
    ): List<ClubMatchPlayerStats> {
        val goalsByPlayer = IntArray(players.size)
        val categories = playersByCategory(players)
        repeat(goals) { goalIndex ->
            goalsByPlayer[(matchIndex + goalIndex) % players.size]++
        }

        return players.mapIndexed { index, player ->
            val passAttempts = 22 + (index * 7 + matchIndex * 3) % 35
            val tacklesAttempted = 2 + (index + matchIndex) % 8
            val isGoalkeeper = index == players.lastIndex
            ClubMatchPlayerStats(
                name = player,
                position = playerPosition(player, categories),
                secondsPlayed = 3_600 + (index + matchIndex) % 4 * 120,
                rating = 6.2 + ((index * 2 + matchIndex) % 12) * 0.2,
                goals = goalsByPlayer[index],
                assists = if (goals > 0 && index == (matchIndex + 1) % players.size) 1 else 0,
                shots = goalsByPlayer[index] + (index + matchIndex) % 3,
                passesMade = passAttempts * (78 + (index + matchIndex) % 18) / 100,
                passAttempts = passAttempts,
                saves = if (isGoalkeeper) 1 + (matchIndex + index) % 5 else 0,
                redCards = 0,
                isManOfTheMatch = index == matchIndex % players.size,
                tacklesMade = tacklesAttempted * (45 + (index * 3 + matchIndex) % 50) / 100,
                tackleAttempts = tacklesAttempted,
                interceptions = (index + matchIndex) % 6,
            )
        }
    }

    private fun results(
        fixture: DemoClubFixture,
        matchType: ProClubMatchType,
    ): List<ClubMatchResult> {
        val fixtures = DemoTeam.fixtures
        val teamIndex = fixtures.indexOfFirst { it.club.key == fixture.club.key }
        val firstMatchIndex = when (matchType) {
            ProClubMatchType.LEAGUE -> 0
            ProClubMatchType.PLAYOFFS -> 6
            ProClubMatchType.FRIENDLIES -> 12
        }
        val scores = listOf(3 to 1, 2 to 2, 2 to 0, 1 to 1, 0 to 2, 4 to 2)
        val now = Clock.System.now()

        return (0 until 3).map { offset ->
            val matchIndex = firstMatchIndex + offset
            val opponent = fixtures[(teamIndex + matchIndex + 1) % fixtures.size]
            val (ourGoals, opponentGoals) = scores[(teamIndex + matchIndex) % scores.size]
            ClubMatchResult(
                matchId = "demo-${fixture.club.key}-${matchType.name.lowercase()}-$offset",
                opponentClubId = opponent.club.eaClubId,
                opponentName = opponent.club.displayName,
                ourGoals = ourGoals,
                opponentGoals = opponentGoals,
                playedAt = now - (matchIndex + 1).days,
                details = ClubMatchDetails(
                    ourTeam = ClubMatchTeamStats(shots = 6 + ourGoals * 2, passesMade = 115 + matchIndex * 3),
                    opponentTeam = ClubMatchTeamStats(shots = 5 + opponentGoals * 2, passesMade = 108 + matchIndex * 2),
                    ourPlayers = matchPlayers(fixture.players, matchIndex, ourGoals),
                    opponentPlayers = matchPlayers(opponent.players, matchIndex + 1, opponentGoals),
                ),
            )
        }
    }

    private fun stats(fixture: DemoClubFixture): ClubStats {
        val teamIndex = DemoTeam.fixtures.indexOfFirst { it.club.key == fixture.club.key }
        val totalMatches = listOf(50, 46, 61, 42)[teamIndex]
        val wins = listOf(31, 28, 38, 24)[teamIndex]
        val draws = listOf(9, 7, 10, 8)[teamIndex]
        val currentDivision = listOf(
            ClubDivision.DIVISION_1,
            ClubDivision.DIVISION_2,
            ClubDivision.ELITE,
            ClubDivision.DIVISION_3,
        )[teamIndex]
        val bestDivision = listOf(
            ClubDivision.ELITE,
            ClubDivision.DIVISION_1,
            ClubDivision.ELITE,
            ClubDivision.DIVISION_2,
        )[teamIndex]

        return ClubStats(
            clubName = fixture.club.displayName,
            totalMatches = totalMatches,
            wins = wins,
            draws = draws,
            losses = totalMatches - wins - draws,
            goalsScored = listOf(104, 96, 128, 83)[teamIndex],
            goalsConceded = listOf(62, 71, 58, 76)[teamIndex],
            players = fixture.players,
            playerStats = playerStatsFor(fixture.players, totalMatches),
            playersByCategory = playersByCategory(fixture.players),
            recentResults = results(fixture, ProClubMatchType.LEAGUE),
            currentDivision = currentDivision,
            leaderboardRank = listOf(42, 68, 17, 105)[teamIndex],
            bestDivision = bestDivision,
            playoffSeasons = listOf(ClubPlayoffSeason("1", bestDivision)),
        )
    }

    private fun demoOrUnavailable(club: ClubDefinition): Result<ClubStats> {
        val fixture = DemoTeam.findFixture(club.key)
            ?: return Result.failure(IllegalStateException("Diese Mannschaft ist im Test-Team offline nicht verfügbar."))
        return Result.success(stats(fixture))
    }

    override suspend fun loadStats(
        club: ClubDefinition,
        matchType: ProClubMatchType,
    ): Result<ClubStats> = if (DemoTeam.isSession || DemoTeam.isDemoClub(club.key)) {
        demoOrUnavailable(club)
    } else {
        real.loadStats(club, matchType)
    }

    override suspend fun searchClubs(query: String): Result<List<ClubDefinition>> = if (DemoTeam.isSession) {
        val normalizedQuery = query.trim()
        Result.success(DemoTeam.clubs.filter { it.displayName.contains(normalizedQuery, ignoreCase = true) })
    } else {
        real.searchClubs(query)
    }

    override suspend fun loadClubSummary(club: ClubDefinition): Result<ClubSearchSummary> {
        val fixture = DemoTeam.findFixture(club.key)
        if (fixture == null) {
            return if (DemoTeam.isSession) {
                Result.failure(IllegalStateException("Diese Mannschaft ist offline nicht verfügbar."))
            } else {
                real.loadClubSummary(club)
            }
        }

        val stats = stats(fixture)
        return Result.success(
            ClubSearchSummary(
                currentDivision = stats.currentDivision,
                bestDivision = stats.bestDivision,
                winRatePercent = stats.winRatePercent(),
                lastActivityAt = stats.recentResults.firstOrNull()?.playedAt,
                totalMatches = stats.totalMatches,
                leaderboardRank = stats.leaderboardRank,
            ),
        )
    }

    override suspend fun loadRecentResults(
        club: ClubDefinition,
        matchType: ProClubMatchType,
        maxResults: Int,
    ): Result<List<ClubMatchResult>> = DemoTeam.findFixture(club.key)?.let { fixture ->
        runCatching {
            require(maxResults > 0) { "Die Anzahl der Spiele muss groesser als 0 sein." }
            results(fixture, matchType).take(maxResults)
        }
    } ?: if (DemoTeam.isSession) {
        Result.failure(IllegalStateException("Diese Mannschaft ist offline nicht verfügbar."))
    } else {
        real.loadRecentResults(club, matchType, maxResults)
    }

    override suspend fun loadRecentResultsWithFallback(
        club: ClubDefinition,
        matchType: ProClubMatchType,
        maxResults: Int,
    ): Result<CachedClubResults> = if (DemoTeam.isSession || DemoTeam.isDemoClub(club.key)) {
        loadRecentResults(club, matchType, maxResults).map { CachedClubResults(it) }
    } else {
        real.loadRecentResultsWithFallback(club, matchType, maxResults)
    }

    override suspend fun loadPlayerNames(): Result<List<String>> = loadPlayerNames(ActiveClub.current)

    override suspend fun loadPlayerNames(club: ClubDefinition): Result<List<String>> =
        DemoTeam.findFixture(club.key)?.let { Result.success(it.players) }
            ?: if (DemoTeam.isSession) {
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
