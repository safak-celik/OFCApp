package com.safakcelik.clubsrating.notifications

import android.content.Intent
import com.example.clubsrating.notifications.FavoriteMatchNotificationNavigation

const val EXTRA_OPEN_AVAILABILITY = "open_availability_tab"
const val FAVORITE_MATCH_TYPE = "favorite_match_finished"
const val FAVORITE_DIVISION_TYPE = "favorite_division_changed"

fun isFavoriteNotificationType(type: String?): Boolean = type == FAVORITE_MATCH_TYPE || type == FAVORITE_DIVISION_TYPE

fun openFavoriteMatchFromIntent(intent: Intent?): Boolean {
    if (intent == null || !isFavoriteNotificationType(intent.getStringExtra("type"))) return false
    return FavoriteMatchNotificationNavigation.openClub(
        clubId = intent.getStringExtra("clubId").orEmpty(),
        platform = intent.getStringExtra("platform").orEmpty(),
        displayName = intent.getStringExtra("displayName").orEmpty(),
    )
}

fun shouldOpenAvailabilityFromIntent(intent: Intent?): Boolean = intent?.getBooleanExtra(EXTRA_OPEN_AVAILABILITY, false) == true
