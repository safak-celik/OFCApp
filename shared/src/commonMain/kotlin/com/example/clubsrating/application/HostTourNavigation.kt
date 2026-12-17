package com.example.clubsrating.application

import androidx.navigation3.runtime.NavKey
import com.example.clubsrating.feature.hosttour.presentation.HostTourDestination

internal fun HostTourDestination.backStack(): List<NavKey> = when (this) {
    HostTourDestination.HOME -> listOf(HomeScreenRoute)
    HostTourDestination.SETTINGS -> listOf(HomeScreenRoute, ProfileRoute)
    HostTourDestination.INVITATIONS -> listOf(HomeScreenRoute, ProfileRoute, TeamInvitationsRoute)
    HostTourDestination.POLL_PARTICIPANTS -> listOf(HomeScreenRoute, PollParticipantSelectionRoute)
}

/** Changes the stack in place and keeps the screens both have in common, so their state and transitions survive. */
internal fun MutableList<NavKey>.showHostTourDestination(destination: HostTourDestination) {
    val target = destination.backStack()
    val shared = zip(target).takeWhile { (current, wanted) -> current == wanted }.size
    while (size > maxOf(shared, 1)) removeAt(lastIndex)
    if (shared == 0) this[0] = target.first()
    addAll(target.drop(size))
}
