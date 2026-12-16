package com.example.clubsrating.core.error

import kotlin.test.Test
import kotlin.test.assertEquals

class AppFailureExceptionTest {
    @Test
    fun aClassifiedFailureKeepsItsReason() {
        AppError.entries.forEach { error -> assertEquals(error, AppFailureException(error, "x").toAppError()) }
    }

    @Test
    fun theReasonIsFoundBehindOtherExceptions() {
        val failure = IllegalStateException("outer", RuntimeException("middle", AppFailureException(AppError.TIMEOUT, "inner")))
        assertEquals(AppError.TIMEOUT, failure.toAppError())
    }

    @Test
    fun theOutermostReasonWins() {
        val failure = AppFailureException(AppError.NO_PERMISSION, "outer", AppFailureException(AppError.TIMEOUT, "inner"))
        assertEquals(AppError.NO_PERMISSION, failure.toAppError())
    }

    @Test
    fun anUnclassifiedFailureIsUnknown() {
        assertEquals(AppError.UNKNOWN, IllegalStateException("something").toAppError())
    }
}
