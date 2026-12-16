package com.example.clubsrating.core.data

import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import dev.gitlive.firebase.firestore.FirebaseFirestoreException

/** Classifies a failed Firestore call. Anything that is not from Firestore is returned as it is. */
internal fun Throwable.asFirestoreFailure(): Throwable = if (this is FirebaseFirestoreException) {
    AppFailureException(firestoreError(code.name), message, this)
} else {
    this
}

/** [codeName] is the name of a Firestore error code; the enum itself cannot be loaded in Android unit tests. */
internal fun firestoreError(codeName: String): AppError = when (codeName) {
    // Firestore reports a missing connection as UNAVAILABLE ("client is offline").
    "UNAVAILABLE" -> AppError.NO_INTERNET
    "DEADLINE_EXCEEDED" -> AppError.TIMEOUT
    "PERMISSION_DENIED", "UNAUTHENTICATED" -> AppError.NO_PERMISSION
    "NOT_FOUND" -> AppError.NOT_FOUND
    "INTERNAL", "RESOURCE_EXHAUSTED" -> AppError.SERVER_UNAVAILABLE
    else -> AppError.UNKNOWN
}
