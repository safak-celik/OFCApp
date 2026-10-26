package com.example.ofcapp.presentation.login

import com.example.ofcapp.base.BaseEvent

sealed interface LoginEvent : BaseEvent {
    data class UpdateClubSearchQuery(val value: String) : LoginEvent

    data class UpdatePlayerSearchQuery(val value: String) : LoginEvent

    data class SelectClub(val clubKey: String) : LoginEvent

    data class SelectPlayer(val playerName: String) : LoginEvent

    data class UpdatePassword(val value: String) : LoginEvent

    data object RefreshRegisteredClubs : LoginEvent

    data object RetryPlayerNames : LoginEvent

    data object SubmitLogin : LoginEvent

    data object ConsumeError : LoginEvent

    data object Logout : LoginEvent
}
