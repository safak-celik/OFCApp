package com.example.clubsrating.feature.poll.domain.repository

/** Identifies whose unfinished ballot it is: one player, in one poll, of one team. */
data class RatingDraftKey(val teamId: String, val pollId: String, val playerName: String)

/** A ballot that was seen to be outstanding while its poll was running. [endTimeMs] is 0 for a poll without a time limit. */
data class OpenBallot(val key: RatingDraftKey, val endTimeMs: Long)

/** Keeps what belongs to a ballot that has not been sent yet. Only the most recent one is stored, on this device. */
interface RatingDraftRepository {
    /** The stored ratings, or an empty map if there is no draft for exactly this [key]. */
    fun load(key: RatingDraftKey): Map<String, Int>

    fun save(
        key: RatingDraftKey,
        ratings: Map<String, Int>,
    )

    fun clear()

    /**
     * Noted while the poll runs, because once it is over the server no longer says whether this player had voted.
     */
    fun openBallot(): OpenBallot?

    fun saveOpenBallot(ballot: OpenBallot)

    fun clearOpenBallot()

    companion object {
        val None: RatingDraftRepository = object : RatingDraftRepository {
            override fun load(key: RatingDraftKey): Map<String, Int> = emptyMap()

            override fun save(
                key: RatingDraftKey,
                ratings: Map<String, Int>,
            ) = Unit

            override fun clear() = Unit

            override fun openBallot(): OpenBallot? = null

            override fun saveOpenBallot(ballot: OpenBallot) = Unit

            override fun clearOpenBallot() = Unit
        }
    }
}
