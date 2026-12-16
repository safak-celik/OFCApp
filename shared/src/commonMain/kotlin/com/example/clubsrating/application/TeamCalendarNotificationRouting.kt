package com.example.clubsrating.application

import com.example.clubsrating.notifications.TeamCalendarNotificationTarget

internal enum class CalendarTeamSwitchAction { WAIT, SWITCH, REPORT_FAILURE }

internal fun canOpenCalendarNotification(
    target: TeamCalendarNotificationTarget,
    session: TeamSessionViewState,
    verifiedRequestId: String?,
): Boolean = session.isLoggedIn &&
    session.isPersonal &&
    verifiedRequestId == target.requestId &&
    !session.switcher.isSwitching &&
    session.selectedClubKey == target.teamId

internal fun calendarTeamSwitchAction(
    target: TeamCalendarNotificationTarget,
    session: TeamSessionViewState,
    attemptedRequestId: String?,
): CalendarTeamSwitchAction = when {
    !session.isLoggedIn || !session.isPersonal || session.selectedClubKey == target.teamId -> CalendarTeamSwitchAction.WAIT
    session.switcher.isSwitching -> CalendarTeamSwitchAction.WAIT
    attemptedRequestId != target.requestId -> CalendarTeamSwitchAction.SWITCH
    session.switcher.hasError -> CalendarTeamSwitchAction.REPORT_FAILURE
    else -> CalendarTeamSwitchAction.WAIT
}
