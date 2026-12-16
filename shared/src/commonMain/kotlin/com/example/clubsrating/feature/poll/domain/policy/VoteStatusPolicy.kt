package com.example.clubsrating.feature.poll.domain.policy

import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext
import kotlin.time.Duration.Companion.seconds

object VoteStatusPolicy {
    private val firstRetryDelay = 1.seconds
    private val maxRetryDelay = 10.seconds

    /**
     * Asks [hasUserVoted] until it gets an answer. A failed lookup says nothing about the vote, so it must not be
     * turned into "has voted". Ends by cancellation when the caller loses interest.
     */
    suspend fun awaitAnswer(hasUserVoted: suspend () -> Result<Boolean>): Boolean {
        var retryDelay = firstRetryDelay
        while (true) {
            val result = hasUserVoted()
            coroutineContext.ensureActive()
            result.onSuccess { return it }
            delay(retryDelay)
            retryDelay = minOf(retryDelay * 2, maxRetryDelay)
        }
    }
}
