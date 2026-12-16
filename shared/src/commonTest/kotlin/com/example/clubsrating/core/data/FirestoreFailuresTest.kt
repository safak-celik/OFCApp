package com.example.clubsrating.core.data

import com.example.clubsrating.core.error.AppError
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class FirestoreFailuresTest {
    @Test
    fun aClientThatIsOfflineMeansNoInternet() {
        assertEquals(AppError.NO_INTERNET, firestoreError("UNAVAILABLE"))
    }

    @Test
    fun aDeniedRequestMeansNoPermission() {
        assertEquals(AppError.NO_PERMISSION, firestoreError("PERMISSION_DENIED"))
        assertEquals(AppError.NO_PERMISSION, firestoreError("UNAUTHENTICATED"))
    }

    @Test
    fun aRequestThatTookTooLongIsATimeout() {
        assertEquals(AppError.TIMEOUT, firestoreError("DEADLINE_EXCEEDED"))
    }

    @Test
    fun aMissingDocumentIsNotFound() {
        assertEquals(AppError.NOT_FOUND, firestoreError("NOT_FOUND"))
    }

    @Test
    fun exceptionsFromElsewhereStayUntouched() {
        val error = IllegalArgumentException("validation")

        assertSame(error, error.asFirestoreFailure())
    }
}
