package com.example.clubsrating.feature.poll.data.repository

import com.example.clubsrating.feature.poll.domain.model.PlayerRatingEntry

/**
 * Turns the published result of one round into rating entries. Who gave a rating is unknown; the voter id only tells
 * the entries of a player within the round apart, and all entries carry the time of the round.
 */
internal fun publishedRatingEntries(
    pollId: String,
    createdAtMs: Long,
    ratingsByPlayer: Map<String, List<Long>>,
): List<PlayerRatingEntry> = ratingsByPlayer.flatMap { (playerName, ratings) ->
    ratings.mapIndexed { index, rating ->
        PlayerRatingEntry(
            playerName = playerName,
            rating = rating.toInt(),
            voterId = "#$index",
            pollId = pollId,
            createdAtMs = createdAtMs,
        )
    }
}

/**
 * Reads the entries of one round, and gives none for a document that cannot be read (a field missing or of another type).
 * One broken result then costs only its own round instead of the ratings of the whole team.
 */
internal fun entriesOrNone(read: () -> List<PlayerRatingEntry>): List<PlayerRatingEntry> = try {
    read()
} catch (_: Exception) {
    emptyList()
}
