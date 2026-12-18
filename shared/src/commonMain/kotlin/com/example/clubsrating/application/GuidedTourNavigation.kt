package com.example.clubsrating.application

import androidx.navigation3.runtime.NavKey
import com.example.clubsrating.feature.guidedtour.presentation.TourDestination

internal val TourDestination.tab: AppTab
    get() = when (this) {
        TourDestination.HOME,
        TourDestination.SETTINGS,
        TourDestination.TEAM_SETTINGS,
        TourDestination.INVITATIONS,
        TourDestination.POLL_PARTICIPANTS,
        -> AppTab.HOME

        TourDestination.SUMMARY -> AppTab.SUMMARY
        TourDestination.CALENDAR -> AppTab.TEAM_CALENDER
        TourDestination.CLUB_STATS -> AppTab.OTIS
    }

/** Back stack of the destination's tab. Tabs other than home are shown at their root. */
internal fun TourDestination.backStack(): List<NavKey> = when (this) {
    TourDestination.HOME -> listOf(HomeScreenRoute)
    TourDestination.SETTINGS -> listOf(HomeScreenRoute, ProfileRoute)
    TourDestination.TEAM_SETTINGS -> listOf(HomeScreenRoute, ProfileRoute, TeamSettingsRoute)
    TourDestination.INVITATIONS -> listOf(HomeScreenRoute, ProfileRoute, TeamSettingsRoute, TeamInvitationsRoute)
    TourDestination.POLL_PARTICIPANTS -> listOf(HomeScreenRoute, PollParticipantSelectionRoute)
    TourDestination.SUMMARY -> listOf(SummaryScreenRoute)
    TourDestination.CALENDAR -> listOf(TeamCalenderScreenRoute)
    TourDestination.CLUB_STATS -> listOf(ClubStatsRoute)
}

/** Changes the stack in place and keeps the screens both have in common, so their state and transitions survive. */
internal fun MutableList<NavKey>.showTourDestination(destination: TourDestination) {
    val target = destination.backStack()
    val shared = zip(target).takeWhile { (current, wanted) -> current == wanted }.size
    while (size > maxOf(shared, 1)) removeAt(lastIndex)
    if (shared == 0) this[0] = target.first()
    addAll(target.drop(size))
}
