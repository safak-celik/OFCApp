package com.example.clubsrating.feature.poll.domain.policy

import com.example.clubsrating.feature.poll.domain.model.PlayerRatingEntry
import com.example.clubsrating.feature.poll.domain.model.PlayerSummary

internal fun aggregatePlayerSummaries(entries: List<PlayerRatingEntry>): List<PlayerSummary> = entries.groupBy { it.playerName }
    .mapNotNull { (playerName, playerEntries) ->
        val invalidKeys = RatingOutlierPolicy.detectInvalidEntryKeys(playerEntries)
        val validEntries = playerEntries.filter { RatingOutlierPolicy.entryKey(it) !in invalidKeys }
        if (validEntries.isEmpty()) {
            null
        } else {
            PlayerSummary(
                playerName = playerName,
                ratingCount = validEntries.size,
                averageRating = validEntries.map { it.rating }.average(),
                totalRatingCount = playerEntries.size,
            )
        }
    }
    .sortedWith(
        compareByDescending<PlayerSummary> { it.averageRating }
            .thenByDescending { it.ratingCount }
            .thenBy { it.playerName },
    )
