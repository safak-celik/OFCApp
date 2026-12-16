package com.example.clubsrating.config

import com.example.clubsrating.base.BaseEvent

sealed interface AppConfigEvent : BaseEvent {
    data object StartMonitoring : AppConfigEvent

    data object RefreshAppStatus : AppConfigEvent
}
