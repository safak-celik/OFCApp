package com.example.clubsrating.feature.clubstats.data.repository

import com.example.clubsrating.core.error.AppError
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
import kotlin.time.Instant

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
    fun staleFallbackKeepsOriginalFetchTimeAndRetriesUntilFreshDataArrives() = runTest {
        var elapsed = Duration.ZERO
        var now = Instant.parse("2026-01-01T10:00:00Z")
        val cache = EaResponseCache(EaCacheConfig(), { now }, { elapsed })
        assertEquals(EaCachedValue(42), cache.getOrLoadWithFallback(key, 5.minutes, String::toInt) { "42" })
        elapsed = 5.minutes
        now = Instant.parse("2026-01-01T10:05:00Z")
        val fetchedAt = Instant.parse("2026-01-01T10:00:00Z")
        assertEquals(EaCachedValue(42, fetchedAt, AppError.UNKNOWN), cache.getOrLoadWithFallback(key, 5.minutes, String::toInt) { error("offline") })
        assertEquals(EaCachedValue(42, fetchedAt, AppError.UNKNOWN), cache.getOrLoadWithFallback(key, 5.minutes, String::toInt) { "invalid" })
        assertFailsWith<IllegalStateException> { cache.getOrLoad(key, 5.minutes, String::toInt) { error("offline") } }
        assertEquals(EaCachedValue(43), cache.getOrLoadWithFallback(key, 5.minutes, String::toInt) { "43" })
        elapsed = 10.minutes
        assertEquals(EaCachedValue(43, now, AppError.UNKNOWN), cache.getOrLoadWithFallback(key, 5.minutes, String::toInt) { error("offline") })
    }

    @Test
    fun staleFallbackDoesNotMaskMissingEvictedOrDisabledEntriesOrCancellation() = runTest {
        val cache = EaResponseCache(EaCacheConfig(maxEntries = 1)) { Duration.ZERO }
        assertFailsWith<IllegalStateException> {
            cache.getOrLoadWithFallback(key, 5.minutes, String::toInt) { error("offline") }
        }
        cache.getOrLoad(key, 5.minutes, String::toInt) { "42" }
        assertFailsWith<IllegalStateException> {
            cache.getOrLoadWithFallback(key, Duration.ZERO, String::toInt) { error("offline") }
        }
        cache.getOrLoad(key.copy(endpoint = "other"), 5.minutes, String::toInt) { "1" }
        assertFailsWith<IllegalStateException> {
            cache.getOrLoadWithFallback(key, 5.minutes, String::toInt) { error("offline") }
        }
        var elapsed = Duration.ZERO
        val expiredCache = EaResponseCache(EaCacheConfig(), { Instant.parse("2026-01-01T10:00:00Z") }, { elapsed })
        expiredCache.getOrLoad(key, 5.minutes, String::toInt) { "42" }
        elapsed = 5.minutes
        assertFailsWith<kotlinx.coroutines.CancellationException> {
            expiredCache.getOrLoadWithFallback(key, 5.minutes, String::toInt) { throw kotlinx.coroutines.CancellationException() }
        }
    }

    @Test
    fun concurrentFailedRefreshSharesRequestWithoutGivingStrictCallersStaleData() = runTest {
        var elapsed = Duration.ZERO
        val fetchedAt = Instant.parse("2026-01-01T10:00:00Z")
        val cache = EaResponseCache(EaCacheConfig(), { fetchedAt }, { elapsed })
        cache.getOrLoad(key, 5.minutes, String::toInt) { "42" }
        elapsed = 5.minutes
        supervisorScope {
            val response = CompletableDeferred<String>()
            val owner = async { cache.getOrLoadWithFallback(key, 5.minutes, String::toInt) { response.await() } }
            runCurrent()
            val strict = async { cache.getOrLoad(key, 5.minutes, String::toInt) { error("Duplicate request") } }
            runCurrent()
            response.completeExceptionally(IllegalStateException("offline"))
            assertEquals(EaCachedValue(42, fetchedAt, AppError.UNKNOWN), owner.await())
            assertFailsWith<IllegalStateException> { strict.await() }
        }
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
