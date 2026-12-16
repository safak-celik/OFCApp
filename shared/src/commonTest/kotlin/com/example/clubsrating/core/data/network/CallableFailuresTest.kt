package com.example.clubsrating.core.data.network

import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.toAppError
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals

class CallableFailuresTest {
    @Test
    fun serverStatusesAreClassified() {
        assertEquals(AppError.SERVER_UNAVAILABLE, FirebaseCallableException("UNAVAILABLE", null, "x").toAppError())
        assertEquals(AppError.NO_PERMISSION, FirebaseCallableException("PERMISSION_DENIED", null, "x").toAppError())
        assertEquals(AppError.TIMEOUT, FirebaseCallableException("DEADLINE_EXCEEDED", null, "x").toAppError())
        assertEquals(AppError.UNKNOWN, FirebaseCallableException("INVALID_ARGUMENT", null, "x").toAppError())
    }

    @Test
    fun aMissingConnectionIsNotAServerProblem() {
        assertEquals(AppError.NO_INTERNET, callableTransportError(IOException("offline")))
        assertEquals(AppError.UNKNOWN, callableTransportError(IllegalStateException("x")))
    }
}
