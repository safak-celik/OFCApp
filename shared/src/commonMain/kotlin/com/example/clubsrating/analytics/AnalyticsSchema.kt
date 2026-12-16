package com.example.clubsrating.analytics

enum class AnalyticsScreen(val value: String) {
    WELCOME("welcome_screen"),
    REGISTER_TEAM("register_team_screen"),
    CLUB_DETAILS("club_details_screen"),
    POLL_PARTICIPANTS("poll_participants_screen"),
    POTD_PARTICIPANTS("potd_participants_screen"),
    POTD_VOTE("potd_vote_screen"),
    POLL_WAITING("poll_waiting_screen"),
    WHATS_NEW("whats_new_screen"),
    HOME("home_screen"),
    POLL("poll_screen"),
    SURVEY("survey_screen"),
    SUMMARY("summary_screen"),
    CLUB_STATS("club_stats_screen"),
    SEARCH_TEAM("search_team_screen"),
    FEEDBACK("feedback_screen"),
    PLAYER_RATINGS_DETAIL("player_ratings_detail_screen"),
    POTD("potd_screen"),
    SETTINGS("settings_screen"),
    TEAM_CALENDAR("team_calendar_screen"),
    ACCOUNT_SIGN_IN("account_sign_in_screen"),
    ACCOUNT_REGISTER("account_register_screen"),
    ACCOUNT_RESET_PASSWORD("account_reset_password_screen"),
    ACCOUNT_VERIFY_EMAIL("account_verify_email_screen"),
    ACCOUNT_CORRECT_EMAIL("account_correct_email_screen"),
    ACCOUNT_LINK_PROVIDER("account_link_provider_screen"),
    ACCOUNT_CHANGE_EMAIL("account_change_email_screen"),
    ACCOUNT("account_screen"),
    ACCOUNT_DELETION("account_deletion_screen"),
    TEAM_HUB("team_hub_screen"),
    TEAM_DETAILS("team_details_screen"),
    TEAM_INVITATIONS("team_invitations_screen"),
    REDEEM_INVITATION("redeem_invitation_screen"),
}

sealed interface AnalyticsEventName {
    val value: String
}

enum class AuthAnalyticsEvent(override val value: String) : AnalyticsEventName {
    REGISTER_TEAM_CLICKED("auth_register_team_clicked"),
    REGISTER_SUBMIT_CLICKED("auth_register_submit_clicked"),
    REGISTER_SUCCEEDED("auth_register_succeeded"),
    REGISTER_FAILED("auth_register_failed"),
    LOGIN_SUBMIT_CLICKED("auth_login_submit_clicked"),
    LOGIN_SUCCEEDED("auth_login_succeeded"),
    LOGIN_FAILED("auth_login_failed"),
    ACCOUNT_CLICKED("auth_account_clicked"),
    INVITATION_CLICKED("auth_invitation_clicked"),
    DEMO_CLICKED("auth_demo_clicked"),
    ACCOUNT_REGISTER_CLICKED("auth_account_register_clicked"),
    ACCOUNT_REGISTER_SUCCEEDED("auth_account_register_succeeded"),
    ACCOUNT_REGISTER_FAILED("auth_account_register_failed"),
    PASSWORD_RESET_REQUESTED("auth_password_reset_requested"),
    VERIFICATION_RESENT("auth_verification_resent"),
    EMAIL_VERIFIED("auth_email_verified"),
    EMAIL_CORRECTION_STARTED("auth_email_correction_started"),
    EMAIL_CORRECTION_COMPLETED("auth_email_correction_completed"),
    PROVIDER_LINKED("auth_provider_linked"),
    PROVIDER_LINK_FAILED("auth_provider_link_failed"),
    PROVIDER_LINK_SKIPPED("auth_provider_link_skipped"),
    SIGNED_OUT("auth_signed_out"),
    SESSION_INVALIDATED("auth_session_invalidated"),
    EMAIL_CHANGE_REQUESTED("auth_email_change_requested"),
    EMAIL_CHANGE_FAILED("auth_email_change_failed"),
    ACCOUNT_DELETION_CONFIRMED("auth_account_deletion_confirmed"),
    ACCOUNT_DELETED("auth_account_deleted"),
    ACCOUNT_DELETION_FAILED("auth_account_deletion_failed"),
}

/** Personal teams: registration extras, overview, management and invitations. */
enum class TeamAnalyticsEvent(override val value: String) : AnalyticsEventName {
    REGISTRATION_CLUB_SELECTED("team_registration_club_selected"),
    DISPUTE_SENT("team_dispute_sent"),
    TEAM_SELECTED("team_selected"),
    MEMBER_ROLE_CHANGED("team_member_role_changed"),
    MEMBER_REMOVED("team_member_removed"),
    TEAM_LEFT("team_left"),
    TEAM_DELETED("team_deleted"),
    INVITATION_CREATED("team_invitation_created"),
    INVITATION_REVOKED("team_invitation_revoked"),
    EA_PLAYERS_IMPORTED("team_ea_players_imported"),
    INVITATION_REDEEM_CLICKED("team_invitation_redeem_clicked"),
    INVITATION_REDEEMED("team_invitation_redeemed"),
    INVITATION_REDEEM_FAILED("team_invitation_redeem_failed"),
    INVITATION_ACCOUNT_REQUIRED("team_invitation_account_required"),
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
    TEAM_HUB("team_hub"),
}

/** How the user signed in, registered or confirmed an account action. */
enum class AnalyticsAuthMethod(val value: String) {
    PASSWORD("password"),
    GOOGLE("google"),
    APPLE("apple"),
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
    const val METHOD = "method"
    const val REASON = "reason"
}

object AnalyticsParamValue {
    const val HOST = "host"
    const val PLAYER = "player"
    const val PREVIOUS = "previous"
    const val NEXT = "next"
    const val LIKE = "like"
    const val DISLIKE = "dislike"
    const val NEW_PLAYER = "new_player"
    const val EXISTING_PLAYER = "existing_player"
}
