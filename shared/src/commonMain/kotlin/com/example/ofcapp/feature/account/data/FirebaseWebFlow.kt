package com.example.ofcapp.feature.account.data

/**
 * Runs a Firebase-owned OAuth web flow that signs in ([link] = false) or links to the current user.
 * Only Android provides it (used for Sign in with Apple); iOS uses the native Apple flow instead.
 */
internal expect suspend fun runFirebaseWebFlow(
    providerId: String,
    link: Boolean,
)
