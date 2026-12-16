package com.example.clubsrating.feature.clubstats.data.repository

import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import com.example.clubsrating.core.error.toAppError
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respondError
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class EaFailuresTest {
    @Test
    fun aRequestWithoutConnectionMeansNoInternet() {
        assertEquals(AppError.NO_INTERNET, eaTransportError(IOException("Unable to resolve host")))
    }

    @Test
    fun aRequestThatTimedOutIsATimeout() {
        assertEquals(AppError.TIMEOUT, eaTransportError(HttpRequestTimeoutException("https://example.test", 1000L)))
    }

    @Test
    fun anAnswerFromEaWithoutDataMeansEaIsUnavailable() {
        assertEquals(AppError.EA_UNAVAILABLE, EaHttpException("HTTP 403").toAppError())
    }

    @Test
    fun anythingElseIsUnknown() {
        assertEquals(AppError.UNKNOWN, IllegalArgumentException("unexpected json").toAppError())
    }

    @Test
    fun aClassifiedFailureIsFoundBehindAWrappingException() {
        val wrapped = IllegalStateException("outer", AppFailureException(AppError.TIMEOUT, "inner"))

        assertEquals(AppError.TIMEOUT, wrapped.toAppError())
    }

    @Test
    fun theCacheReportsWhyItServedOldData() = runTest {
        var elapsed = Duration.ZERO
        val fetchedAt = Instant.parse("2026-12-16T13:32:00Z")
        val cache = EaResponseCache(EaCacheConfig(), now = { fetchedAt }, elapsedTime = { elapsed })
        val key = EaRequestKey("stats", emptyMap())
        cache.getOrLoadWithFallback(key, 5.minutes, String::toInt) { "42" }
        elapsed = 6.minutes

        val stale = cache.getOrLoadWithFallback(key, 5.minutes, String::toInt) { throw EaHttpException("HTTP 403") }

        assertEquals(EaCachedValue(42, fetchedAt, AppError.EA_UNAVAILABLE), stale)
    }

    @Test
    fun loadingStatsInFlightModeEndsUpAsNoInternet() = runTest {
        assertEquals(AppError.NO_INTERNET, loadStatsError { throw IOException("The Internet connection appears to be offline.") })
    }

    @Test
    fun loadingStatsWhileEaBlocksEndsUpAsEaUnavailable() = runTest {
        assertEquals(AppError.EA_UNAVAILABLE, loadStatsError { respondError(HttpStatusCode.Forbidden) })
    }

    private suspend fun loadStatsError(handler: suspend MockRequestHandleScope.() -> HttpResponseData): AppError? {
        val client = HttpClient(MockEngine { handler() })
        return try {
            EaClubStatsRepository(client).loadStats(ClubDefinition("test", "123", "common-gen5", "Example United")).exceptionOrNull()?.toAppError()
        } finally {
            client.close()
        }
    }
}
