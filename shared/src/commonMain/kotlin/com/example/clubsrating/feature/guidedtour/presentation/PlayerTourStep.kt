package com.example.clubsrating.feature.guidedtour.presentation

import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.player_tour_calendar_text
import clubsrating.composeapp.generated.resources.player_tour_calendar_title
import clubsrating.composeapp.generated.resources.player_tour_club_stats_text
import clubsrating.composeapp.generated.resources.player_tour_club_stats_title
import clubsrating.composeapp.generated.resources.player_tour_home_text
import clubsrating.composeapp.generated.resources.player_tour_home_title
import clubsrating.composeapp.generated.resources.player_tour_settings_text
import clubsrating.composeapp.generated.resources.player_tour_settings_title
import clubsrating.composeapp.generated.resources.player_tour_summary_text
import clubsrating.composeapp.generated.resources.player_tour_summary_title
import clubsrating.composeapp.generated.resources.player_tour_voting_text
import clubsrating.composeapp.generated.resources.player_tour_voting_title
import clubsrating.composeapp.generated.resources.player_tour_welcome_text
import clubsrating.composeapp.generated.resources.player_tour_welcome_title
import com.example.clubsrating.components.tour.TourTarget
import com.example.clubsrating.feature.guidedtour.domain.GuidedTour
import org.jetbrains.compose.resources.StringResource

/** The tour for players: where to find what, in the order of the bottom bar. */
enum class PlayerTourStep(
    override val destination: TourDestination,
    override val target: TourTarget?,
    override val title: StringResource,
    override val text: StringResource,
) : TourStep {
    WELCOME(
        destination = TourDestination.HOME,
        target = null,
        title = Res.string.player_tour_welcome_title,
        text = Res.string.player_tour_welcome_text,
    ),
    HOME(
        destination = TourDestination.HOME,
        target = TourTarget.TAB_HOME,
        title = Res.string.player_tour_home_title,
        text = Res.string.player_tour_home_text,
    ),
    VOTING(
        destination = TourDestination.HOME,
        target = TourTarget.VOTING_INVITATION_EXAMPLE,
        title = Res.string.player_tour_voting_title,
        text = Res.string.player_tour_voting_text,
    ),
    SUMMARY(
        destination = TourDestination.SUMMARY,
        target = TourTarget.TAB_SUMMARY,
        title = Res.string.player_tour_summary_title,
        text = Res.string.player_tour_summary_text,
    ),
    CALENDAR(
        destination = TourDestination.CALENDAR,
        target = TourTarget.TAB_CALENDAR,
        title = Res.string.player_tour_calendar_title,
        text = Res.string.player_tour_calendar_text,
    ),
    CLUB_STATS(
        destination = TourDestination.CLUB_STATS,
        target = TourTarget.TAB_CLUB_STATS,
        title = Res.string.player_tour_club_stats_title,
        text = Res.string.player_tour_club_stats_text,
    ),
    SETTINGS(
        destination = TourDestination.HOME,
        target = TourTarget.SETTINGS_BUTTON,
        title = Res.string.player_tour_settings_title,
        text = Res.string.player_tour_settings_text,
    ),
    ;

    override val tour: GuidedTour get() = GuidedTour.PLAYER
}
