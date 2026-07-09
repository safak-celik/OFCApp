package com.example.ofcapp.presentation.login.register

import com.example.ofcapp.base.BaseEvent

sealed interface RegisterTeamScreenEvent : BaseEvent {
    data class UpdateTeamSearchQuery(val value: String) : RegisterTeamScreenEvent

    data class SelectTeam(val clubKey: String) : RegisterTeamScreenEvent
}
