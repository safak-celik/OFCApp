package com.example.ofcapp.notifications

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

data class FavoriteMatchNotificationTarget(val clubId: String, val platform: String, val displayName: String, val requestId: String)

object FavoriteMatchNotificationNavigation {
    private val pendingTarget = MutableStateFlow<FavoriteMatchNotificationTarget?>(null)
    val pending = pendingTarget.asStateFlow()

    @OptIn(ExperimentalUuidApi::class)
    fun openClub(
        clubId: String,
        platform: String,
        displayName: String,
    ): Boolean {
        if (!clubId.matches(Regex("[0-9]{1,20}")) ||
            platform !in listOf("common-gen5", "common-gen4", "nx") ||
            displayName.isBlank() ||
            displayName.length > 120
        ) {
            println("Invalid favorite match notification navigation payload")
            return false
        }
        pendingTarget.value = FavoriteMatchNotificationTarget(clubId, platform, displayName, Uuid.random().toString())
        return true
    }

    fun consume(requestId: String) {
        val target = pendingTarget.value
        if (target?.requestId == requestId) pendingTarget.compareAndSet(target, null)
    }
}
