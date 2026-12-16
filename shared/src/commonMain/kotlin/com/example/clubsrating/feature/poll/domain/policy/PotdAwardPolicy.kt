package com.example.clubsrating.feature.poll.domain.policy

/** Decides what to store when a round's winner is finalized, which may happen several times and on several devices. */
object PotdAwardPolicy {
    data class Award<T : Any>(val winner: T, val storeWinner: Boolean, val updateCurrentWinner: Boolean)

    /**
     * A winner that was already awarded stays, whatever the votes say now. The team's current winner is only
     * touched while the round is still the current one. Null when there is nobody to award.
     */
    fun <T : Any> decide(
        awarded: T?,
        counted: T?,
        roundId: String,
        currentRoundId: String?,
    ): Award<T>? {
        val winner = awarded ?: counted ?: return null
        return Award(
            winner = winner,
            storeWinner = awarded == null,
            updateCurrentWinner = roundId == currentRoundId,
        )
    }
}
