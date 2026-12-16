package com.example.clubsrating.core.error

/** A failure that a data source has already classified. [message] is for logs, never for the UI. */
open class AppFailureException(val error: AppError, message: String?, cause: Throwable? = null) : IllegalStateException(message, cause)

fun Throwable.toAppError(): AppError = generateSequence(this) { it.cause }
    .filterIsInstance<AppFailureException>()
    .firstOrNull()
    ?.error ?: AppError.UNKNOWN
