package com.example.clubsrating.feature.poll.domain.repository

/** Identifies whose unfinished ballot it is: one player, in one poll, of one team. */
data class RatingDraftKey(val teamId: String, val pollId: String, val playerName: String)

/** Keeps the ratings a player has given but not sent yet. Only the most recent draft is stored, on this device. */
interface RatingDraftRepository {
    /** The stored ratings, or an empty map if there is no draft for exactly this [key]. */
    fun load(key: RatingDraftKey): Map<String, Int>

    fun save(
        key: RatingDraftKey,
        ratings: Map<String, Int>,
    )

    fun clear()

    companion object {
        val None: RatingDraftRepository = object : RatingDraftRepository {
            override fun load(key: RatingDraftKey): Map<String, Int> = emptyMap()

            override fun save(
                key: RatingDraftKey,
                ratings: Map<String, Int>,
            ) = Unit

            override fun clear() = Unit
        }
    }
}
