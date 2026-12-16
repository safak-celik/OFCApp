package com.example.clubsrating.feature.account.presentation

import androidx.compose.runtime.Composable

/** Opens the inbox of the mail app so the user can reach the verification link; null if the platform cannot. */
@Composable
internal expect fun rememberMailAppOpener(): (() -> Unit)?
