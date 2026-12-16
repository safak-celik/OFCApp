package com.safakcelik.clubsrating.notifications

import android.content.Intent
import com.example.clubsrating.notifications.FavoriteMatchNotificationNavigation
import com.example.clubsrating.notifications.TeamCalendarNotificationNavigation

const val FAVORITE_MATCH_TYPE = "favorite_match_finished"
const val FAVORITE_DIVISION_TYPE = "favorite_division_changed"
const val TEAM_EVENT_TYPE = "team_event_created"

fun isFavoriteNotificationType(type: String?): Boolean = type == FAVORITE_MATCH_TYPE || type == FAVORITE_DIVISION_TYPE

fun openFavoriteMatchFromIntent(intent: Intent?): Boolean {
    if (intent == null || !isFavoriteNotificationType(intent.getStringExtra("type"))) return false
    return FavoriteMatchNotificationNavigation.openClub(
        clubId = intent.getStringExtra("clubId").orEmpty(),
        platform = intent.getStringExtra("platform").orEmpty(),
        displayName = intent.getStringExtra("displayName").orEmpty(),
    )
}

fun openTeamCalendarEventFromIntent(intent: Intent?): Boolean {
    if (intent?.getStringExtra("type") != TEAM_EVENT_TYPE) return false
    return TeamCalendarNotificationNavigation.openEvent(
        teamId = intent.getStringExtra("clubId").orEmpty(),
        eventId = intent.getStringExtra("eventId").orEmpty(),
    )
}
