package com.example.clubsrating.notifications

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.uuid.Uuid

data class TeamCalendarNotificationTarget(val teamId: String, val eventId: String, val requestId: String)

object TeamCalendarNotificationNavigation {
    private val pendingTarget = MutableStateFlow<TeamCalendarNotificationTarget?>(null)
    val pending = pendingTarget.asStateFlow()

    fun openEvent(
        teamId: String,
        eventId: String,
    ): Boolean {
        if (!teamId.matches(Regex("pt_(common-gen[45]|nx)_[0-9]{1,20}")) ||
            eventId.isBlank() ||
            eventId.length > 128 ||
            eventId == "." ||
            eventId == ".." ||
            eventId.any { it == '/' || it < ' ' || it == '\u007f' }
        ) {
            println("Invalid team calendar notification navigation payload")
            return false
        }
        pendingTarget.value = TeamCalendarNotificationTarget(teamId, eventId, Uuid.random().toString())
        return true
    }

    fun consume(requestId: String) {
        val target = pendingTarget.value
        if (target?.requestId == requestId) pendingTarget.compareAndSet(target, null)
    }
}
