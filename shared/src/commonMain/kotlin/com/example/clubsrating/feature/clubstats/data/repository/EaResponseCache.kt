package com.example.clubsrating.feature.clubstats.data.repository

import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.toAppError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant
import kotlin.time.TimeSource

/** [staleSince] and [staleError] are set when loading failed and an expired entry was served instead. */
internal data class EaCachedValue<T>(val value: T, val staleSince: Instant? = null, val staleError: AppError? = null)

internal data class EaRequestKey(val endpoint: String, val parameters: Map<String, String>, val validationTarget: String? = null) {
    val textBytes: Long
        get() = 2L * (endpoint.length + parameters.entries.sumOf { it.key.length + it.value.length } + (validationTarget?.length ?: 0))
}

internal fun monotonicElapsedTime(): () -> Duration {
    val origin = TimeSource.Monotonic.markNow()
    return { origin.elapsedNow() }
}

internal class EaResponseCache(
    private val config: EaCacheConfig,
    private val now: () -> Instant = { Clock.System.now() },
    private val elapsedTime: () -> Duration,
) {
    private data class Entry(val body: String, val expiresAt: Duration, val fetchedAt: Instant, val textBytes: Long)

    private val mutex = Mutex()
    private val entries = linkedMapOf<EaRequestKey, Entry>()
    private val inFlight = mutableMapOf<EaRequestKey, CompletableDeferred<String>>()
    private var textBytes = 0L

    suspend fun <T> getOrLoad(
        key: EaRequestKey,
        lifetime: Duration,
        parse: (String) -> T,
        load: suspend () -> String,
    ): T {
        while (true) {
            var cached: Entry? = null
            var owner = false
            val pending = mutex.withLock {
                val now = elapsedTime()
                cached = entries[key]?.takeIf { lifetime > Duration.ZERO && it.expiresAt > now }?.also {
                    entries.remove(key)
                    entries[key] = it
                }
                if (cached != null) {
                    null
                } else {
                    inFlight[key] ?: CompletableDeferred<String>().also {
                        inFlight[key] = it
                        owner = true
                    }
                }
            }
            cached?.let { return parse(it.body) }
            checkNotNull(pending)
            if (!owner) {
                val body = try {
                    pending.await()
                } catch (error: CancellationException) {
                    currentCoroutineContext().ensureActive()
                    // A cancelled screen must not cancel another screen's identical request.
                    continue
                }
                return parse(body)
            }
            try {
                val body = load()
                val value = parse(body)
                currentCoroutineContext().ensureActive()
                withContext(NonCancellable) {
                    mutex.withLock {
                        val size = body.length * 2L + key.textBytes
                        if (lifetime > Duration.ZERO && size <= config.maxTextBytes) {
                            remove(key)
                            while (entries.isNotEmpty() && (entries.size >= config.maxEntries || textBytes + size > config.maxTextBytes)) {
                                remove(entries.keys.first())
                            }
                            entries[key] = Entry(body, elapsedTime() + lifetime, now(), size)
                            textBytes += size
                        }
                        inFlight.remove(key)
                        pending.complete(body)
                    }
                }
                return value
            } catch (error: Throwable) {
                withContext(NonCancellable) {
                    mutex.withLock {
                        if (inFlight[key] === pending) inFlight.remove(key)
                        pending.completeExceptionally(error)
                    }
                }
                throw error
            }
        }
    }

    suspend fun <T> getOrLoadWithFallback(
        key: EaRequestKey,
        lifetime: Duration,
        parse: (String) -> T,
        load: suspend () -> String,
    ): EaCachedValue<T> = try {
        EaCachedValue(getOrLoad(key, lifetime, parse, load))
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        val stale = mutex.withLock {
            if (lifetime <= Duration.ZERO) {
                null
            } else {
                entries.remove(key)?.also { entries[key] = it }
            }
        } ?: throw error
        val isExpired = stale.expiresAt <= elapsedTime()
        EaCachedValue(parse(stale.body), stale.fetchedAt.takeIf { isExpired }, error.toAppError().takeIf { isExpired })
    }

    private fun remove(key: EaRequestKey) {
        entries.remove(key)?.let { textBytes -= it.textBytes }
    }
}
