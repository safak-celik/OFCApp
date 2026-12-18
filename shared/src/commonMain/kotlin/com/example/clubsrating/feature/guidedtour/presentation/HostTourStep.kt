package com.example.clubsrating.feature.guidedtour.presentation

import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.host_tour_add_players_text
import clubsrating.composeapp.generated.resources.host_tour_add_players_title
import clubsrating.composeapp.generated.resources.host_tour_create_code_text
import clubsrating.composeapp.generated.resources.host_tour_create_code_title
import clubsrating.composeapp.generated.resources.host_tour_finish_text
import clubsrating.composeapp.generated.resources.host_tour_finish_title
import clubsrating.composeapp.generated.resources.host_tour_open_invitations_text
import clubsrating.composeapp.generated.resources.host_tour_open_invitations_title
import clubsrating.composeapp.generated.resources.host_tour_open_settings_text
import clubsrating.composeapp.generated.resources.host_tour_open_settings_title
import clubsrating.composeapp.generated.resources.host_tour_open_voting_text
import clubsrating.composeapp.generated.resources.host_tour_open_voting_title
import clubsrating.composeapp.generated.resources.host_tour_pick_participants_text
import clubsrating.composeapp.generated.resources.host_tour_pick_participants_title
import clubsrating.composeapp.generated.resources.host_tour_potd_text
import clubsrating.composeapp.generated.resources.host_tour_potd_title
import clubsrating.composeapp.generated.resources.host_tour_start_poll_text
import clubsrating.composeapp.generated.resources.host_tour_start_poll_title
import clubsrating.composeapp.generated.resources.host_tour_welcome_text
import clubsrating.composeapp.generated.resources.host_tour_welcome_title
import com.example.clubsrating.components.tour.TourTarget
import com.example.clubsrating.feature.guidedtour.domain.GuidedTour
import org.jetbrains.compose.resources.StringResource

/** The tour in the order it is shown. Players come before the poll: a new host is alone in the team. */
enum class HostTourStep(
    override val destination: TourDestination,
    override val target: TourTarget?,
    override val title: StringResource,
    override val text: StringResource,
) : TourStep {
    WELCOME(
        destination = TourDestination.HOME,
        target = null,
        title = Res.string.host_tour_welcome_title,
        text = Res.string.host_tour_welcome_text,
    ),
    OPEN_SETTINGS(
        destination = TourDestination.HOME,
        target = TourTarget.SETTINGS_BUTTON,
        title = Res.string.host_tour_open_settings_title,
        text = Res.string.host_tour_open_settings_text,
    ),
    OPEN_INVITATIONS(
        destination = TourDestination.TEAM_SETTINGS,
        target = TourTarget.SETTINGS_INVITE_PLAYERS,
        title = Res.string.host_tour_open_invitations_title,
        text = Res.string.host_tour_open_invitations_text,
    ),
    ADD_PLAYERS(
        destination = TourDestination.INVITATIONS,
        target = TourTarget.INVITATIONS_ADD_PLAYERS,
        title = Res.string.host_tour_add_players_title,
        text = Res.string.host_tour_add_players_text,
    ),
    CREATE_CODE(
        destination = TourDestination.INVITATIONS,
        target = TourTarget.INVITATIONS_ROSTER,
        title = Res.string.host_tour_create_code_title,
        text = Res.string.host_tour_create_code_text,
    ),
    OPEN_VOTING(
        destination = TourDestination.HOME,
        target = TourTarget.VOTING_POLL_ACTION,
        title = Res.string.host_tour_open_voting_title,
        text = Res.string.host_tour_open_voting_text,
    ),
    PICK_PARTICIPANTS(
        destination = TourDestination.POLL_PARTICIPANTS,
        target = TourTarget.POLL_PARTICIPANTS,
        title = Res.string.host_tour_pick_participants_title,
        text = Res.string.host_tour_pick_participants_text,
    ),
    START_POLL(
        destination = TourDestination.POLL_PARTICIPANTS,
        target = TourTarget.POLL_START_BUTTON,
        title = Res.string.host_tour_start_poll_title,
        text = Res.string.host_tour_start_poll_text,
    ),
    PLAYER_OF_THE_DAY(
        destination = TourDestination.HOME,
        target = TourTarget.VOTING_POTD_ACTION,
        title = Res.string.host_tour_potd_title,
        text = Res.string.host_tour_potd_text,
    ),
    FINISH(
        destination = TourDestination.HOME,
        target = null,
        title = Res.string.host_tour_finish_title,
        text = Res.string.host_tour_finish_text,
    ),
    ;

    override val tour: GuidedTour get() = GuidedTour.HOST
}
