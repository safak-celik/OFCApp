package com.example.ofcapp.analytics

enum class AnalyticsScreen(val value: String) {
    LOGIN("login_screen"),
    HOME("home_screen"),
    POLL("poll_screen"),
    SURVEY("survey_screen"),
    SUMMARY("summary_screen"),
    AVAILABILITY("availability_screen"),
    CLUB_STATS("club_stats_screen"),
    CLUB_PLAYER_DETAIL("club_player_detail_screen"),
    FEEDBACK("feedback_screen"),
    HOST_PASSWORD_OVERVIEW("host_password_overview_screen"),
    PLAYER_RATINGS_DETAIL("player_ratings_detail_screen"),
    POTD("potd_screen"),
    SETTINGS("settings_screen"),
    TEAM_CALENDAR("team_calendar_screen"),
}

sealed interface AnalyticsEventName {
    val value: String
}

enum class AuthAnalyticsEvent(override val value: String) : AnalyticsEventName {
    LOGIN_SUBMIT_CLICKED("auth_login_submit_clicked"),
    LOGIN_SUCCEEDED("auth_login_succeeded"),
}

enum class PollAnalyticsEvent(override val value: String) : AnalyticsEventName {
    START_CTA_CLICKED("poll_start_cta_clicked"),
    JOIN_CTA_CLICKED("poll_join_cta_clicked"),
    PARTICIPANT_SELECTION_OPENED("poll_participant_selection_opened"),
    SURVEY_SUBMIT_CLICKED("poll_survey_submit_clicked"),
}

enum class PotdAnalyticsEvent(override val value: String) : AnalyticsEventName {
    START_CTA_CLICKED("potd_start_cta_clicked"),
    JOIN_CTA_CLICKED("potd_join_cta_clicked"),
}

enum class SettingsAnalyticsEvent(override val value: String) : AnalyticsEventName {
    ANALYTICS_CONSENT_SHEET_OPENED("settings_analytics_consent_sheet_opened"),
    ANALYTICS_CONSENT_UPDATED("settings_analytics_consent_updated"),
    THEME_MODE_CHANGED("settings_theme_mode_changed"),
    THEME_COLOR_MODE_CHANGED("settings_theme_color_mode_changed"),
    HOST_PASSWORD_OVERVIEW_OPENED("settings_host_password_overview_opened"),
    LOGOUT_CLICKED("settings_logout_clicked"),
}

enum class TeamCalendarAnalyticsEvent(override val value: String) : AnalyticsEventName {
    MONTH_NAVIGATED("team_calendar_month_navigated"),
    DATE_SELECTED("team_calendar_date_selected"),
    CREATE_DIALOG_OPENED("team_calendar_create_dialog_opened"),
    EVENT_CREATE_CONFIRMED("team_calendar_event_create_confirmed"),
    EVENT_DELETED("team_calendar_event_deleted"),
    REACTION_TOGGLED("team_calendar_reaction_toggled"),
    PARTICIPANTS_DIALOG_OPENED("team_calendar_participants_dialog_opened"),
}

object AnalyticsParamKey {
    const val ROLE = "role"
    const val ENABLED = "enabled"
    const val THEME_MODE = "theme_mode"
    const val THEME_COLOR_MODE = "theme_color_mode"
    const val DIRECTION = "direction"
    const val REACTION = "reaction"
}

object AnalyticsParamValue {
    const val HOST = "host"
    const val PLAYER = "player"
    const val PREVIOUS = "previous"
    const val NEXT = "next"
    const val LIKE = "like"
    const val DISLIKE = "dislike"
}
