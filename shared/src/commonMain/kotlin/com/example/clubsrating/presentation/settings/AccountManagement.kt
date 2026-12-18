package com.example.clubsrating.presentation.settings

/** What the account management page offers: sign out, change the email, join or register a team and delete the account. */
data class AccountManagement(
    val email: String?,
    val canChangeEmail: Boolean,
    val onChangeEmail: () -> Unit,
    val onSignOut: () -> Unit,
    val onJoinTeam: () -> Unit,
    val onRegisterTeam: () -> Unit,
    val onDelete: () -> Unit,
)
