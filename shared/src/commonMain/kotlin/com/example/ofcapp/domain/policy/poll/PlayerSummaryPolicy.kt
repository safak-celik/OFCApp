package com.example.ofcapp.domain.policy.poll

import com.example.ofcapp.domain.model.poll.PlayerRatingEntry
import com.example.ofcapp.domain.model.poll.PlayerSummary

internal fun aggregatePlayerSummaries(entries: List<PlayerRatingEntry>): List<PlayerSummary> =
    entries.groupBy { it.playerName }
        .mapNotNull { [playerName, playerEntries] ->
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
