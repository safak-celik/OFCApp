package com.example.clubsrating.feature.poll.domain.policy

import kotlin.coroutines.cancellation.CancellationException

object VotingAutoEndPolicy {
    /**
     * Runs [autoEnd] as a follow-up to a vote that is already stored. Only hosts may end a round, for everyone else
     * the server does it. A failure must not be reported as a failed vote.
     */
    suspend fun afterVote(
        isHost: Boolean,
        autoEnd: suspend () -> Unit,
    ) {
        if (!isHost) return
        try {
            autoEnd()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            // The round stays open until the server, the deadline or the host ends it.
        }
    }
}
