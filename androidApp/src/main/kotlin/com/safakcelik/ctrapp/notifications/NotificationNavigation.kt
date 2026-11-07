package com.safakcelik.ctrapp.notifications

import android.content.Intent
import com.example.ofcapp.notifications.FavoriteMatchNotificationNavigation

const val EXTRA_OPEN_AVAILABILITY = "open_availability_tab"
const val FAVORITE_MATCH_TYPE = "favorite_match_finished"

fun openFavoriteMatchFromIntent(intent: Intent?): Boolean {
    if (intent?.getStringExtra("type") != FAVORITE_MATCH_TYPE) return false
    return FavoriteMatchNotificationNavigation.openClub(
        clubId = intent.getStringExtra("clubId").orEmpty(),
        platform = intent.getStringExtra("platform").orEmpty(),
        displayName = intent.getStringExtra("displayName").orEmpty(),
    )
}

fun shouldOpenAvailabilityFromIntent(intent: Intent?): Boolean = intent?.getBooleanExtra(EXTRA_OPEN_AVAILABILITY, false) == true
