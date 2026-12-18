package com.example.clubsrating.application

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.a11y_calendar
import clubsrating.composeapp.generated.resources.a11y_home
import clubsrating.composeapp.generated.resources.a11y_ofc
import clubsrating.composeapp.generated.resources.a11y_summary
import clubsrating.composeapp.generated.resources.nav_tab_calendar
import clubsrating.composeapp.generated.resources.nav_tab_club_stats
import clubsrating.composeapp.generated.resources.nav_tab_home
import clubsrating.composeapp.generated.resources.nav_tab_summary
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import org.jetbrains.compose.resources.StringResource

sealed interface AppRoute : NavKey

@Serializable
data object HomeScreenRoute : AppRoute

@Serializable
data object PollScreenRoute : AppRoute

@Serializable
data object PollParticipantSelectionRoute : AppRoute

@Serializable
data object TeamCalenderScreenRoute : AppRoute

@Serializable
data object SurveyScreenRoute : AppRoute

@Serializable
data object PotdScreenRoute : AppRoute

@Serializable
data object PotdParticipantSelectionRoute : AppRoute

@Serializable
data object PotdVoteRoute : AppRoute

@Serializable
data object SummaryScreenRoute : AppRoute

@Serializable
data object PollVoteSubmittedWaitingScreenRoute : AppRoute

@Serializable
data class PlayerRatingsDetailRoute(val playerName: String) : AppRoute

@Serializable
data object ClubStatsRoute : AppRoute

@Serializable
data object ClubSearchRoute : AppRoute

@Serializable
data class ClubDetailsRoute(val clubId: String, val platform: String, val displayName: String) : AppRoute

@Serializable
data object ProfileRoute : AppRoute

@Serializable
data object ExperimentalSettingsRoute : AppRoute

@Serializable
data object AccountManagementRoute : AppRoute

@Serializable
data object TeamSettingsRoute : AppRoute

@Serializable
data object AppearanceSettingsRoute : AppRoute

@Serializable
data object FeedbackRoute : AppRoute

@Serializable
data object TeamMembersRoute : AppRoute

@Serializable
data object TeamInvitationsRoute : AppRoute

@Serializable
data object TeamLeaveRoute : AppRoute

@Serializable
data object TeamDeleteRoute : AppRoute

@Serializable
data class VotingClosedRoute(val endedByHost: Boolean) : AppRoute

internal val appNav3SerializersModule =
    SerializersModule {
        polymorphic(NavKey::class) {
            subclass(HomeScreenRoute::class, HomeScreenRoute.serializer())
            subclass(PollScreenRoute::class, PollScreenRoute.serializer())
            subclass(PollParticipantSelectionRoute::class, PollParticipantSelectionRoute.serializer())
            subclass(TeamCalenderScreenRoute::class, TeamCalenderScreenRoute.serializer())
            subclass(SurveyScreenRoute::class, SurveyScreenRoute.serializer())
            subclass(PotdScreenRoute::class, PotdScreenRoute.serializer())
            subclass(PotdParticipantSelectionRoute::class, PotdParticipantSelectionRoute.serializer())
            subclass(PotdVoteRoute::class, PotdVoteRoute.serializer())
            subclass(SummaryScreenRoute::class, SummaryScreenRoute.serializer())
            subclass(PollVoteSubmittedWaitingScreenRoute::class, PollVoteSubmittedWaitingScreenRoute.serializer())
            subclass(PlayerRatingsDetailRoute::class, PlayerRatingsDetailRoute.serializer())
            subclass(ClubStatsRoute::class, ClubStatsRoute.serializer())
            subclass(ClubSearchRoute::class, ClubSearchRoute.serializer())
            subclass(ClubDetailsRoute::class, ClubDetailsRoute.serializer())
            subclass(ProfileRoute::class, ProfileRoute.serializer())
            subclass(ExperimentalSettingsRoute::class, ExperimentalSettingsRoute.serializer())
            subclass(AccountManagementRoute::class, AccountManagementRoute.serializer())
            subclass(TeamSettingsRoute::class, TeamSettingsRoute.serializer())
            subclass(AppearanceSettingsRoute::class, AppearanceSettingsRoute.serializer())
            subclass(FeedbackRoute::class, FeedbackRoute.serializer())
            subclass(VotingClosedRoute::class, VotingClosedRoute.serializer())
            subclass(TeamMembersRoute::class, TeamMembersRoute.serializer())
            subclass(TeamInvitationsRoute::class, TeamInvitationsRoute.serializer())
            subclass(TeamLeaveRoute::class, TeamLeaveRoute.serializer())
            subclass(TeamDeleteRoute::class, TeamDeleteRoute.serializer())
        }
    }

val appNav3Config =
    SavedStateConfiguration {
        serializersModule = appNav3SerializersModule
    }

enum class AppTab(val labelRes: StringResource, val contentDescriptionRes: StringResource, val icon: @Composable (String) -> Unit) {
    HOME(Res.string.nav_tab_home, Res.string.a11y_home, { desc ->
        Icon(Icons.Default.Home, contentDescription = desc)
    }),
    SUMMARY(Res.string.nav_tab_summary, Res.string.a11y_summary, { desc ->
        Icon(Icons.Default.Assessment, contentDescription = desc)
    }),
    TEAM_CALENDER(Res.string.nav_tab_calendar, Res.string.a11y_calendar, { desc ->
        Icon(Icons.Default.CalendarMonth, contentDescription = desc)
    }),
    OTIS(Res.string.nav_tab_club_stats, Res.string.a11y_ofc, { desc ->
        Icon(Icons.Default.SportsSoccer, contentDescription = desc)
    }),
}
