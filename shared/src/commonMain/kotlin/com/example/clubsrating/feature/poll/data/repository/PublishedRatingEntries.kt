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
