package com.example.ofcapp.analytics

enum class AnalyticsScreen(val value: String) {
    WELCOME("welcome_screen"),
    REGISTER_TEAM("register_team_screen"),
    CLUB_DETAILS("club_details_screen"),
    POLL_PARTICIPANTS("poll_participants_screen"),
    POTD_PARTICIPANTS("potd_participants_screen"),
    POTD_VOTE("potd_vote_screen"),
    POLL_WAITING("poll_waiting_screen"),
    WHATS_NEW("whats_new_screen"),
    LOGIN("login_screen"),
    HOME("home_screen"),
    POLL("poll_screen"),
    SURVEY("survey_screen"),
    SUMMARY("summary_screen"),
    CLUB_STATS("club_stats_screen"),
    SEARCH_TEAM("search_team_screen"),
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
    REGISTER_TEAM_CLICKED("auth_register_team_clicked"),
    EXISTING_TEAM_CLICKED("auth_existing_team_clicked"),
    REGISTER_SUBMIT_CLICKED("auth_register_submit_clicked"),
    REGISTER_SUCCEEDED("auth_register_succeeded"),
    REGISTER_FAILED("auth_register_failed"),
    SUPPORT_MAIL_CLICKED("auth_support_mail_clicked"),
    LOGIN_SUBMIT_CLICKED("auth_login_submit_clicked"),
    LOGIN_SUCCEEDED("auth_login_succeeded"),
    LOGIN_FAILED("auth_login_failed"),
    ACCOUNT_CLICKED("auth_account_clicked"),
    INVITATION_CLICKED("auth_invitation_clicked"),
    DEMO_CLICKED("auth_demo_clicked"),
}

enum class PollAnalyticsEvent(override val value: String) : AnalyticsEventName {
    ROUND_STARTED("poll_round_started"),
    FINISH_CLICKED("poll_finish_clicked"),
    SUMMARY_CLICKED("poll_summary_clicked"),
    START_CTA_CLICKED("poll_start_cta_clicked"),
    JOIN_CTA_CLICKED("poll_join_cta_clicked"),
    SURVEY_SUBMIT_CLICKED("poll_survey_submit_clicked"),
}

enum class PotdAnalyticsEvent(override val value: String) : AnalyticsEventName {
    ROUND_STARTED("potd_round_started"),
    VOTE_SUBMIT_CLICKED("potd_vote_submit_clicked"),
    VOTE_SUCCEEDED("potd_vote_succeeded"),
    START_CTA_CLICKED("potd_start_cta_clicked"),
    JOIN_CTA_CLICKED("potd_join_cta_clicked"),
}

enum class SettingsAnalyticsEvent(override val value: String) : AnalyticsEventName {
    ANALYTICS_CONSENT_SHEET_OPENED("settings_analytics_consent_sheet_opened"),
    ANALYTICS_CONSENT_UPDATED("settings_analytics_consent_updated"),
    THEME_MODE_CHANGED("settings_theme_mode_changed"),
    THEME_COLOR_MODE_CHANGED("settings_theme_color_mode_changed"),
    HOST_PASSWORD_OVERVIEW_OPENED("settings_host_password_overview_opened"),
    FEEDBACK_OPENED("settings_feedback_opened"),
    LOGOUT_CLICKED("settings_logout_clicked"),
}

enum class TeamCalendarAnalyticsEvent(override val value: String) : AnalyticsEventName {
    EVENT_DETAILS_OPENED("team_calendar_event_details_opened"),
    MONTH_NAVIGATED("team_calendar_month_navigated"),
    DATE_SELECTED("team_calendar_date_selected"),
    CREATE_DIALOG_OPENED("team_calendar_create_dialog_opened"),
    EVENT_CREATE_CONFIRMED("team_calendar_event_create_confirmed"),
    EVENT_DELETED("team_calendar_event_deleted"),
    REACTION_TOGGLED("team_calendar_reaction_toggled"),
    PARTICIPANTS_DIALOG_OPENED("team_calendar_participants_dialog_opened"),
    EXPORT_CLICKED("team_calendar_export_clicked"),
    EXPORT_SUCCEEDED("team_calendar_export_succeeded"),
    EXPORT_FAILED("team_calendar_export_failed"),
}

enum class BannerAnalyticsEvent(override val value: String) : AnalyticsEventName {
    SHOWN("invitation_shown"),
    JOIN_CLICKED("invitation_join_clicked"),
    DISMISSED("invitation_dismissed"),
}

enum class FeatureAnalyticsEvent(override val value: String) : AnalyticsEventName {
    CLUB_SEARCH_EXECUTED("club_search_executed"),
    CLUB_COMPARISON_OPENED("club_comparison_opened"),
    CLUB_COMPARISON_STARTED("club_comparison_started"),
    CLUB_SELECTED("club_selected"),
    CLUB_PLAYER_DETAIL_OPENED("club_player_detail_opened"),
    HOME_UPCOMING_CALENDAR_EVENT_CLICKED("home_upcoming_calendar_event_clicked"),
    FAVORITE_TOGGLED("club_favorite_toggled"),
    MATCH_NOTIFICATIONS_TOGGLED("club_match_notifications_toggled"),
    HISTORY_CLEARED("club_history_cleared"),
    MATCH_DETAILS_OPENED("match_details_opened"),
    CLUB_FILTER_CHANGED("club_filter_changed"),
    LINEUP_EDIT_STARTED("lineup_edit_started"),
    LINEUP_SAVE_CLICKED("lineup_save_clicked"),
    LINEUP_SAVED("lineup_saved"),
    LINEUP_VISIBILITY_CHANGED("lineup_visibility_changed"),
    LINEUP_SHARE_INVOKED("lineup_share_invoked"),
    FEEDBACK_CLOSE_CLICKED("feedback_close_clicked"),
    FEEDBACK_SUBMIT_CLICKED("feedback_submit_clicked"),
    FEEDBACK_SUCCEEDED("feedback_succeeded"),
    FEEDBACK_FAILED("feedback_failed"),
    WHATS_NEW_DISMISSED("whats_new_dismissed"),
}

enum class AnalyticsSource(val value: String) {
    HOME("home"),
    NAVIGATION("navigation"),
    SEARCH("search"),
    FAVORITES("favorites"),
    HISTORY("history"),
    OWN_CLUB("own_club"),
    CLUB_DETAILS("club_details"),
}

enum class AnalyticsInvitation(val value: String) {
    POLL("poll"),
    POTD("potd"),
    CALENDAR("calendar"),
}

enum class AnalyticsFilter(val value: String) {
    MATCH_TYPE("match_type"),
    TOP_PERFORMER("top_performer"),
}

object AnalyticsParamKey {
    const val SOURCE = "source"
    const val KIND = "kind"
    const val COUNT = "count"
    const val FILTER = "filter"
    const val VALUE = "value"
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
