package com.example.clubsrating.feature.account.data

internal enum class WebFlowMode { SIGN_IN, LINK, REAUTHENTICATE }

/**
 * Runs a Firebase-owned OAuth web flow for the current user.
 * Only Android provides it (used for Sign in with Apple); iOS uses the native Apple flow instead.
 */
internal expect suspend fun runFirebaseWebFlow(
    providerId: String,
    mode: WebFlowMode,
)
