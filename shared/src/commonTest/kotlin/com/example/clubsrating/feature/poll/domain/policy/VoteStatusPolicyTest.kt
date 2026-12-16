package com.example.clubsrating.feature.poll.domain.policy

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class VoteStatusPolicyTest {
    @Test
    fun anAnswerIsReturnedRightAway() = runTest {
        assertTrue(VoteStatusPolicy.awaitAnswer { Result.success(true) })
        assertFalse(VoteStatusPolicy.awaitAnswer { Result.success(false) })
        assertEquals(0, currentTime)
    }

    @Test
    fun aFailedLookupIsNotTakenForACastVote() = runTest {
        var calls = 0
        val answer = VoteStatusPolicy.awaitAnswer {
            if (++calls < 3) Result.failure(IllegalStateException("offline")) else Result.success(false)
        }

        assertFalse(answer)
        assertEquals(3, calls)
    }

    @Test
    fun retriesSlowDownToOneEveryTenSeconds() = runTest {
        val callTimes = mutableListOf<Long>()
        VoteStatusPolicy.awaitAnswer {
            callTimes += currentTime
            if (callTimes.size < 7) Result.failure(IllegalStateException("offline")) else Result.success(false)
        }

        assertEquals(listOf(0L, 1_000L, 3_000L, 7_000L, 15_000L, 25_000L, 35_000L), callTimes)
    }

    @Test
    fun cancellingStopsTheRetries() = runTest {
        var calls = 0
        val waiting = async {
            VoteStatusPolicy.awaitAnswer {
                calls++
                Result.failure(IllegalStateException("offline"))
            }
        }
        runCurrent()
        waiting.cancel()
        advanceTimeBy(60_000)

        assertEquals(1, calls)
    }
}
