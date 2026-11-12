package com.example.ofcapp.data.repository.clubstats

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class EaResponseCacheTest {
    private val key = EaRequestKey("matches", mapOf("platform" to "nx", "clubId" to "100"))

    @Test
    fun usesCompletionTimeAndExpiresAtTheExactBoundaryWithoutExtendingOnReads() = runTest {
        val cache = EaResponseCache(EaCacheConfig()) { testScheduler.currentTime.milliseconds }
        var loads = 0
        suspend fun read() = cache.getOrLoad(key, 5.minutes, String::toInt) {
            loads++
            kotlinx.coroutines.delay(100)
            "42"
        }
        assertEquals(42, read())
        testScheduler.advanceTimeBy(5.minutes.inWholeMilliseconds - 1)
        assertEquals(42, read())
        assertEquals(1, loads)
        testScheduler.advanceTimeBy(1)
        assertEquals(42, read())
        assertEquals(2, loads)
    }

    @Test
    fun concurrentIdenticalRequestsShareTheResponseButParseForEachCaller() = runTest {
        val cache = EaResponseCache(EaCacheConfig()) { Duration.ZERO }
        val response = CompletableDeferred<String>()
        var loads = 0
        val first = async {
            cache.getOrLoad(key, 5.minutes, String::toInt) {
                loads++
                response.await()
            }
        }
        runCurrent()
        val second = async { cache.getOrLoad(key, 5.minutes, { it.toInt() * 2 }) { error("Duplicate request") } }
        runCurrent()
        response.complete("21")
        assertEquals(21, first.await())
        assertEquals(42, second.await())
        assertEquals(1, loads)
    }

    @Test
    fun cancellingTheOwnerLetsAnActiveWaiterRetryAndCacheItsOwnResult() = runTest {
        val cache = EaResponseCache(EaCacheConfig()) { Duration.ZERO }
        val owner = async { cache.getOrLoad(key, 5.minutes, String::toInt) { awaitCancellation() } }
        runCurrent()
        val waiter = async { cache.getOrLoad(key, 5.minutes, String::toInt) { "42" } }
        runCurrent()
        owner.cancelAndJoin()
        assertEquals(42, waiter.await())
        assertEquals(42, cache.getOrLoad(key, 5.minutes, String::toInt) { error("Not cached") })
    }

    @Test
    fun cancellingAWaiterDoesNotCancelTheOwnerOrOtherWaiters() = runTest {
        val cache = EaResponseCache(EaCacheConfig()) { Duration.ZERO }
        val response = CompletableDeferred<String>()
        val owner = async { cache.getOrLoad(key, 5.minutes, String::toInt) { response.await() } }
        runCurrent()
        val waiter = async { cache.getOrLoad(key, 5.minutes, String::toInt) { error("Duplicate request") } }
        runCurrent()
        waiter.cancelAndJoin()
        response.complete("42")
        assertEquals(42, owner.await())
        assertEquals(42, cache.getOrLoad(key, 5.minutes, String::toInt) { error("Not cached") })
    }

    @Test
    fun networkAndValidationFailuresAreSharedButNeverCached() = runTest {
        val cache = EaResponseCache(EaCacheConfig()) { Duration.ZERO }
        supervisorScope {
            val response = CompletableDeferred<String>()
            val owner = async { cache.getOrLoad(key, 5.minutes, String::toInt) { response.await() } }
            runCurrent()
            val waiter = async { cache.getOrLoad(key, 5.minutes, String::toInt) { error("Duplicate request") } }
            runCurrent()
            response.complete("not a number")
            assertFailsWith<NumberFormatException> { owner.await() }
            assertFailsWith<NumberFormatException> { waiter.await() }
        }
        assertFailsWith<IllegalStateException> {
            cache.getOrLoad(key, 5.minutes, String::toInt) { error("network failed") }
        }
        assertEquals(42, cache.getOrLoad(key, 5.minutes, String::toInt) { "42" })
    }

    @Test
    fun evictsLeastRecentlyUsedEntriesWhenTheEntryLimitIsReached() = runTest {
        val cache = EaResponseCache(EaCacheConfig(maxEntries = 2)) { Duration.ZERO }
        val second = key.copy(endpoint = "second")
        val third = key.copy(endpoint = "third")
        cache.getOrLoad(key, 5.minutes, { it }) { "first" }
        cache.getOrLoad(second, 5.minutes, { it }) { "second" }
        cache.getOrLoad(key, 5.minutes, { it }) { error("Not cached") }
        cache.getOrLoad(third, 5.minutes, { it }) { "third" }
        assertEquals("reloaded", cache.getOrLoad(second, 5.minutes, { it }) { "reloaded" })
    }

    @Test
    fun textBudgetIncludesKeysAndOversizedResponsesAreNotRetained() = runTest {
        val cache = EaResponseCache(EaCacheConfig(maxTextBytes = 2 * key.textBytes + 8)) { Duration.ZERO }
        val second = key.copy(endpoint = "matches2")
        cache.getOrLoad(key, 5.minutes, { it }) { "12" }
        cache.getOrLoad(second, 5.minutes, { it }) { "345" }
        assertEquals("reloaded", cache.getOrLoad(key, 5.minutes, { it }) { "reloaded" })
        val oversized = key.copy(endpoint = "oversized")
        repeat(2) {
            assertEquals("x".repeat(1000), cache.getOrLoad(oversized, 5.minutes, { it }) { "x".repeat(1000) })
        }
        assertEquals("small", cache.getOrLoad(oversized, 5.minutes, { it }) { "small" })
    }

    @Test
    fun zeroLifetimeDisablesRetentionAndConfigurationRejectsInvalidLimits() = runTest {
        val cache = EaResponseCache(EaCacheConfig()) { Duration.ZERO }
        assertEquals("first", cache.getOrLoad(key, Duration.ZERO, { it }) { "first" })
        assertEquals("second", cache.getOrLoad(key, Duration.ZERO, { it }) { "second" })
        assertFailsWith<IllegalArgumentException> { EaCacheConfig(matches = (-1).minutes) }
        assertFailsWith<IllegalArgumentException> { EaCacheConfig(bestDivision = Duration.INFINITE) }
        assertFailsWith<IllegalArgumentException> { EaCacheConfig(maxEntries = 0) }
        assertFailsWith<IllegalArgumentException> { EaCacheConfig(maxTextBytes = 0) }
        assertTrue(EaCacheConfig(matches = Duration.ZERO).matches == Duration.ZERO)
    }
}
