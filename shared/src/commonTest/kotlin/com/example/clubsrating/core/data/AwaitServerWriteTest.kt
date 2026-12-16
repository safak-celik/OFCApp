package com.example.clubsrating.core.data

import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class AwaitServerWriteTest {
    @Test
    fun aWriteTheServerConfirmsInTimeSucceeds() = runTest {
        var written = false
        awaitServerWrite {
            delay(9.seconds)
            written = true
        }
        assertTrue(written)
    }

    @Test
    fun aWriteThatIsNeverConfirmedIsReportedAsPending() = runTest {
        val failure = assertFailsWith<AppFailureException> { awaitServerWrite { awaitCancellation() } }
        assertEquals(AppError.SEND_PENDING, failure.error)
    }

    @Test
    fun aRejectedWriteKeepsItsOwnFailure() = runTest {
        val failure = assertFailsWith<AppFailureException> {
            awaitServerWrite { throw AppFailureException(AppError.NO_PERMISSION, "denied") }
        }
        assertEquals(AppError.NO_PERMISSION, failure.error)
    }
}
