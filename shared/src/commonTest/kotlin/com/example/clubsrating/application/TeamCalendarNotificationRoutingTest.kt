package com.example.clubsrating.application

import com.example.clubsrating.notifications.TeamCalendarNotificationTarget
import kotlin.test.Test
import kotlin.test.assertEquals

class TeamCalendarNotificationRoutingTest {
    private val target = TeamCalendarNotificationTarget("pt_nx_2", "event", "request")
    private val teamA = TeamSessionViewState(isLoggedIn = true, isPersonal = true, selectedClubKey = "pt_nx_1")

    @Test
    fun notificationSwitchesOnlyForAnotherPersonalTeam() {
        assertEquals(CalendarTeamSwitchAction.SWITCH, calendarTeamSwitchAction(target, teamA, null))
        assertEquals(CalendarTeamSwitchAction.WAIT, calendarTeamSwitchAction(target, teamA.copy(isPersonal = false), null))
        assertEquals(CalendarTeamSwitchAction.WAIT, calendarTeamSwitchAction(target, teamA.copy(isLoggedIn = false), null))
        assertEquals(CalendarTeamSwitchAction.WAIT, calendarTeamSwitchAction(target, teamA.copy(selectedClubKey = target.teamId), null))
    }

    @Test
    fun pendingSwitchAndNewerNotificationAreHandledWithoutDuplicateSwitches() {
        val switching = teamA.copy(switcher = TeamSwitcherState(isSwitching = true))
        assertEquals(CalendarTeamSwitchAction.WAIT, calendarTeamSwitchAction(target, switching, "older-request"))
        assertEquals(CalendarTeamSwitchAction.SWITCH, calendarTeamSwitchAction(target, teamA, "older-request"))
        assertEquals(CalendarTeamSwitchAction.WAIT, calendarTeamSwitchAction(target, teamA, target.requestId))
        val failed = teamA.copy(switcher = TeamSwitcherState(hasError = true))
        assertEquals(CalendarTeamSwitchAction.REPORT_FAILURE, calendarTeamSwitchAction(target, failed, target.requestId))
    }
}
