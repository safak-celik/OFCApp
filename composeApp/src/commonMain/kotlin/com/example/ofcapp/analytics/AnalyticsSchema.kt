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

object AnalyticsParamKey {
    const val ROLE = "role"
}

object AnalyticsParamValue {
    const val HOST = "host"
    const val PLAYER = "player"
}
