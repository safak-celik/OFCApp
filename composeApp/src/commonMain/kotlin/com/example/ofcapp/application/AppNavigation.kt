package com.example.ofcapp.application

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.a11y_availability
import ofcapp.composeapp.generated.resources.a11y_home
import ofcapp.composeapp.generated.resources.a11y_ofc
import ofcapp.composeapp.generated.resources.a11y_profile
import ofcapp.composeapp.generated.resources.a11y_summary
import ofcapp.composeapp.generated.resources.nav_tab_availability
import ofcapp.composeapp.generated.resources.nav_tab_club_stats
import ofcapp.composeapp.generated.resources.nav_tab_home
import ofcapp.composeapp.generated.resources.nav_tab_profile
import ofcapp.composeapp.generated.resources.nav_tab_summary
import org.jetbrains.compose.resources.StringResource

sealed interface AppRoute : NavKey

@Serializable
data object HomeScreenRoute : AppRoute

@Serializable
data object PollScreenRoute : AppRoute

@Serializable
data object PollParticipantSelectionRoute : AppRoute

@Serializable
data object AvailabilityScreenRoute : AppRoute

@Serializable
data object AvailabilityDatePickerRoute : AppRoute

@Serializable
data object AvailabilityTimePickerRoute : AppRoute

@Serializable
data object AvailabilitySummaryRoute : AppRoute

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
data object HostPasswordOverviewRoute : AppRoute

@Serializable
data class PlayerRatingsDetailRoute(val playerName: String) : AppRoute

@Serializable
data object ClubStatsRoute : AppRoute

@Serializable
data class OtisProClubPlayerDetailRoute(val playerName: String) : AppRoute

@Serializable
data object ProfileRoute : AppRoute

val appNav3Config =
    SavedStateConfiguration {
        serializersModule =
            SerializersModule {
                polymorphic(NavKey::class) {
                    subclass(HomeScreenRoute::class, HomeScreenRoute.serializer())
                    subclass(PollScreenRoute::class, PollScreenRoute.serializer())
                    subclass(PollParticipantSelectionRoute::class, PollParticipantSelectionRoute.serializer())
                    subclass(AvailabilityScreenRoute::class, AvailabilityScreenRoute.serializer())
                    subclass(AvailabilityDatePickerRoute::class, AvailabilityDatePickerRoute.serializer())
                    subclass(AvailabilityTimePickerRoute::class, AvailabilityTimePickerRoute.serializer())
                    subclass(AvailabilitySummaryRoute::class, AvailabilitySummaryRoute.serializer())
                    subclass(SurveyScreenRoute::class, SurveyScreenRoute.serializer())
                    subclass(PotdScreenRoute::class, PotdScreenRoute.serializer())
                    subclass(PotdParticipantSelectionRoute::class, PotdParticipantSelectionRoute.serializer())
                    subclass(PotdVoteRoute::class, PotdVoteRoute.serializer())
                    subclass(SummaryScreenRoute::class, SummaryScreenRoute.serializer())
                    subclass(HostPasswordOverviewRoute::class, HostPasswordOverviewRoute.serializer())
                    subclass(PlayerRatingsDetailRoute::class, PlayerRatingsDetailRoute.serializer())
                    subclass(ClubStatsRoute::class, ClubStatsRoute.serializer())
                    subclass(OtisProClubPlayerDetailRoute::class, OtisProClubPlayerDetailRoute.serializer())
                    subclass(ProfileRoute::class, ProfileRoute.serializer())
                }
            }
    }

enum class AppTab(val labelRes: StringResource, val contentDescriptionRes: StringResource, val icon: @Composable (String) -> Unit) {
    HOME(Res.string.nav_tab_home, Res.string.a11y_home, { desc ->
        Icon(Icons.Default.Home, contentDescription = desc)
    }),
    SUMMARY(Res.string.nav_tab_summary, Res.string.a11y_summary, { desc ->
        Icon(Icons.Default.Assessment, contentDescription = desc)
    }),
    AVAILABILITY(Res.string.nav_tab_availability, Res.string.a11y_availability, { desc ->
        Icon(Icons.Default.Gamepad, contentDescription = desc)
    }),
    OTIS(Res.string.nav_tab_club_stats, Res.string.a11y_ofc, { desc ->
        Icon(Icons.Default.SportsSoccer, contentDescription = desc)
    }),
    PROFILE(Res.string.nav_tab_profile, Res.string.a11y_profile, { desc ->
        Icon(Icons.Default.Person, contentDescription = desc)
    }),
}
