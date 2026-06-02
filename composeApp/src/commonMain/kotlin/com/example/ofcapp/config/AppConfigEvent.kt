package com.example.ofcapp.config

import com.example.ofcapp.base.BaseEvent

sealed interface AppConfigEvent : BaseEvent {
    data object StartMonitoring : AppConfigEvent

    data object RefreshAppStatus : AppConfigEvent
}
