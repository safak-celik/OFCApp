package com.example.ofcapp.presentation.login.register

import com.example.ofcapp.base.BaseEvent

sealed interface RegisterTeamScreenEvent : BaseEvent {
    data class UpdateTeamSearchQuery(val value: String) : RegisterTeamScreenEvent

    data class SelectTeam(val clubKey: String) : RegisterTeamScreenEvent

    data class ToggleHostPlayer(val playerName: String) : RegisterTeamScreenEvent

    data class UpdateEmail(val value: String) : RegisterTeamScreenEvent

    data object NextStep : RegisterTeamScreenEvent

    data object PreviousStep : RegisterTeamScreenEvent

    data object Reset : RegisterTeamScreenEvent

    data class EmailAppError(val value: Boolean) : RegisterTeamScreenEvent

    data object SubmitRegistration : RegisterTeamScreenEvent
}
