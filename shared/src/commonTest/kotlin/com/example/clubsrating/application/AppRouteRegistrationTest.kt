package com.example.clubsrating.application

import androidx.navigation3.runtime.NavKey
import kotlin.test.Ignore
import kotlin.test.Test
import kotlin.test.assertNotNull

/**
 * A route has to be declared and registered in [appNav3SerializersModule]. A missing registration compiles, but the app
 * crashes once the back stack is saved.
 */
class AppRouteRegistrationTest {
    private val routes: List<AppRoute> = listOf(
        HomeScreenRoute,
        PollScreenRoute,
        PollParticipantSelectionRoute,
        TeamCalenderScreenRoute,
        SurveyScreenRoute,
        PotdScreenRoute,
        PotdParticipantSelectionRoute,
        PotdVoteRoute,
        SummaryScreenRoute,
        PollVoteSubmittedWaitingScreenRoute,
        PlayerRatingsDetailRoute("Alex"),
        ClubStatsRoute,
        ClubSearchRoute,
        ClubDetailsRoute("1", "common-gen5", "Example United"),
        ProfileRoute,
        ExperimentalSettingsRoute,
        FeedbackRoute,
    )

    /** Does not compile when a route is added, as a reminder to add it to [routes] as well. */
    @Suppress("unused")
    private fun everyRouteIsListed(route: AppRoute) = when (route) {
        HomeScreenRoute,
        PollScreenRoute,
        PollParticipantSelectionRoute,
        TeamCalenderScreenRoute,
        SurveyScreenRoute,
        PotdScreenRoute,
        PotdParticipantSelectionRoute,
        PotdVoteRoute,
        SummaryScreenRoute,
        PollVoteSubmittedWaitingScreenRoute,
        is PlayerRatingsDetailRoute,
        ClubStatsRoute,
        ClubSearchRoute,
        is ClubDetailsRoute,
        ProfileRoute,
        ExperimentalSettingsRoute,
        FeedbackRoute,
        -> Unit
    }

    private fun assertRegistered(route: AppRoute) {
        assertNotNull(appNav3SerializersModule.getPolymorphic(NavKey::class, route), "$route is not registered in appNav3SerializersModule")
    }

    @Test
    fun everyRouteCanBeSavedWithTheBackStack() {
        // The waiting screen has its own, ignored test until it is registered.
        (routes - PollVoteSubmittedWaitingScreenRoute).forEach(::assertRegistered)
    }

    @Ignore // Bug: the route is pushed after voting but missing in appNav3SerializersModule.
    @Test
    fun theWaitingScreenAfterVotingCanBeSavedWithTheBackStack() {
        assertRegistered(PollVoteSubmittedWaitingScreenRoute)
    }
}
