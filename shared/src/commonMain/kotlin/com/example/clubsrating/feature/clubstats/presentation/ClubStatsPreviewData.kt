package com.example.clubsrating.feature.clubstats.presentation

import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.feature.clubstats.domain.model.ClubDivision
import com.example.clubsrating.feature.clubstats.domain.model.ClubMatchResult
import com.example.clubsrating.feature.clubstats.domain.model.ClubPlayerStats
import com.example.clubsrating.feature.clubstats.domain.model.ClubPlayoffSeason
import com.example.clubsrating.feature.clubstats.domain.model.ClubStats
import kotlin.time.Instant

internal object ClubStatsPreviewData {
    val club = ClubDefinition("preview_club", "100", "common-gen5", "Example United")
    val clubs = listOf(
        club,
        ClubDefinition("preview_rivals", "200", "common-gen4", "Riverside FC"),
        ClubDefinition("preview_city", "300", "nx", "City Athletic"),
    )
    val stats = ClubStats(
        clubName = club.displayName,
        totalMatches = 24,
        wins = 15,
        draws = 4,
        losses = 5,
        goalsScored = 48,
        goalsConceded = 27,
        currentDivision = ClubDivision.DIVISION_1,
        leaderboardRank = 42,
        bestDivision = ClubDivision.ELITE,
        playoffSeasons = listOf(
            ClubPlayoffSeason("4", ClubDivision.ELITE),
            ClubPlayoffSeason("4", ClubDivision.ELITE),
            ClubPlayoffSeason("4", ClubDivision.ELITE),
        ),
        players = listOf("Alex", "Sam", "Jordan"),
        playerStats = listOf(
            ClubPlayerStats("Alex", 24, 18, 8, 87, tackleSuccessRate = 67),
            ClubPlayerStats("Sam", 22, 12, 14, 91, tackleSuccessRate = 75),
            ClubPlayerStats("Jordan", 20, 8, 10, 84, tackleSuccessRate = 0),
        ),
        recentResults = listOf(
            ClubMatchResult("preview-1", "200", "Riverside FC", 3, 1, Instant.parse("2026-10-23T18:30:00Z")),
            ClubMatchResult("preview-2", "300", "City Athletic", 2, 2, Instant.parse("2026-10-22T19:15:00Z")),
            ClubMatchResult("preview-3", "400", "Northside United", 0, 1, Instant.parse("2026-10-21T18:00:00Z")),
        ),
    )
}
