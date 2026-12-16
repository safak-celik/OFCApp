package com.example.clubsrating.core.data

import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Firestore does not fail a write while offline, it queues it and waits for the server. Wrap only the write itself:
 * the [AppError.SEND_PENDING] this throws promises the user that something was queued.
 */
internal suspend fun awaitServerWrite(
    timeout: Duration = 10.seconds,
    write: suspend () -> Unit,
) {
    withTimeoutOrNull(timeout) {
        write()
        true
    } ?: throw AppFailureException(AppError.SEND_PENDING, "The write was not confirmed within $timeout.")
}
