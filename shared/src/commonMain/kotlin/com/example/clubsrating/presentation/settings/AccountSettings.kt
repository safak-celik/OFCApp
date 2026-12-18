package com.example.clubsrating.presentation.settings

/** The single account card of the settings: it shows who is signed in and opens the account management page. */
data class AccountSettings(val email: String?, val onOpen: () -> Unit)
