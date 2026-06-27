package com.example.ofcapp.di

import com.example.ofcapp.auth.FirebaseLoginRepository
import com.example.ofcapp.auth.LoginRepository
import com.example.ofcapp.config.AppConfigService
import com.example.ofcapp.config.AppConfigViewModel
import com.example.ofcapp.config.FirebaseAppConfigService
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.firebase.PotdViewModel
import com.example.ofcapp.screens.availability.AvailabilityViewModel
import com.example.ofcapp.screens.availability.teamcalendar.CreateTeamCalendarEventUseCase
import com.example.ofcapp.screens.availability.teamcalendar.DeleteTeamCalendarEventUseCase
import com.example.ofcapp.screens.availability.teamcalendar.FirestoreTeamCalendarRepository
import com.example.ofcapp.screens.availability.teamcalendar.ObserveTeamCalendarEventsUseCase
import com.example.ofcapp.screens.availability.teamcalendar.TeamCalendarRepository
import com.example.ofcapp.screens.availability.teamcalendar.TeamCalendarScreenViewModel
import com.example.ofcapp.screens.availability.teamcalendar.ToggleTeamCalendarReactionUseCase
import com.example.ofcapp.screens.clubstats.ClubStatsRepository
import com.example.ofcapp.screens.clubstats.ClubStatsViewModel
import com.example.ofcapp.screens.clubstats.EaClubStatsRepository
import com.example.ofcapp.screens.clubstats.details.PlayerDetailViewModel
import com.example.ofcapp.screens.feedback.FeedbackScreenViewModel
import com.example.ofcapp.screens.home.HomeViewModel
import com.example.ofcapp.screens.login.LoginViewModel
import com.example.ofcapp.screens.onboarding.AppTourViewModel
import com.example.ofcapp.screens.onboarding.googleanalytics.PrivacyConsentViewModel
import com.example.ofcapp.screens.settings.SettingsScreenViewModel
import com.example.ofcapp.screens.settings.hostpasswordoverview.HostPasswordOverviewViewModel
import com.example.ofcapp.screens.summary.SummaryViewModel
import com.example.ofcapp.screens.summary.details.PlayerRatingsDetailViewModel
import com.example.ofcapp.screens.survey.SurveyScreenViewModel
import com.example.ofcapp.screens.whatsnew.NewInTheAppViewModel
import com.example.ofcapp.usecases.AvailabilityRepository
import com.example.ofcapp.usecases.EndAvailabilityAsHostUseCase
import com.example.ofcapp.usecases.EndPollUseCase
import com.example.ofcapp.usecases.EndPotdAsHostUseCase
import com.example.ofcapp.usecases.FeedbackRepository
import com.example.ofcapp.usecases.FirestoreAvailabilityRepository
import com.example.ofcapp.usecases.FirestoreFeedbackRepository
import com.example.ofcapp.usecases.FirestorePollRepository
import com.example.ofcapp.usecases.FirestorePotdRepository
import com.example.ofcapp.usecases.HasUserVotedAvailabilityUseCase
import com.example.ofcapp.usecases.HasUserVotedPotdUseCase
import com.example.ofcapp.usecases.HasUserVotedUseCase
import com.example.ofcapp.usecases.IsCurrentUserHostAvailabilityUseCase
import com.example.ofcapp.usecases.IsCurrentUserHostPotdUseCase
import com.example.ofcapp.usecases.IsCurrentUserHostUseCase
import com.example.ofcapp.usecases.LoadCurrentPollSummaryUseCase
import com.example.ofcapp.usecases.LoadCurrentPotdWinnerUseCase
import com.example.ofcapp.usecases.LoadCurrentUserAvailabilityVoteUseCase
import com.example.ofcapp.usecases.LoadPlayerPotdTitlesCountUseCase
import com.example.ofcapp.usecases.LoadPlayerRatingsUseCase
import com.example.ofcapp.usecases.ObserveAvailabilityStateUseCase
import com.example.ofcapp.usecases.ObservePollStateUseCase
import com.example.ofcapp.usecases.ObservePotdStateUseCase
import com.example.ofcapp.usecases.PollRepository
import com.example.ofcapp.usecases.PotdRepository
import com.example.ofcapp.usecases.ResetAllRatingsAsHostUseCase
import com.example.ofcapp.usecases.StartAvailabilityAsHostUseCase
import com.example.ofcapp.usecases.StartPollAsHostUseCase
import com.example.ofcapp.usecases.StartPotdAsHostUseCase
import com.example.ofcapp.usecases.SubmitAppFeedbackUseCase
import com.example.ofcapp.usecases.SubmitAvailabilityVoteUseCase
import com.example.ofcapp.usecases.SubmitPotdVoteUseCase
import com.example.ofcapp.usecases.SubmitRatingsUseCase
import com.russhwolf.settings.Settings
import org.koin.core.module.Module
import org.koin.dsl.module

val appModule: Module =
    module {
        // Persistenter Key-Value-Speicher (SharedPrefs / NSUserDefaults / Preferences)
        single<Settings> { Settings() }

        // Repositories
        single<LoginRepository> { FirebaseLoginRepository() }
        single<AppConfigService> { FirebaseAppConfigService() }
        single<PollRepository> { FirestorePollRepository() }
        single<PotdRepository> { FirestorePotdRepository() }
        single<AvailabilityRepository> { FirestoreAvailabilityRepository() }
        single<FeedbackRepository> { FirestoreFeedbackRepository() }
        single<ClubStatsRepository> { EaClubStatsRepository() }
        single<TeamCalendarRepository> { FirestoreTeamCalendarRepository() }

        // Team Calendar UseCases
        factory { ObserveTeamCalendarEventsUseCase(get()) }
        factory { CreateTeamCalendarEventUseCase(get()) }
        factory { DeleteTeamCalendarEventUseCase(get()) }
        factory { ToggleTeamCalendarReactionUseCase(get()) }

        // Poll UseCases
        factory { StartPollAsHostUseCase(get()) }
        factory { SubmitRatingsUseCase(get()) }
        factory { ObservePollStateUseCase(get()) }
        factory { EndPollUseCase(get()) }
        factory { ResetAllRatingsAsHostUseCase(get()) }
        factory { HasUserVotedUseCase(get()) }
        factory { IsCurrentUserHostUseCase(get()) }
        factory { LoadCurrentPollSummaryUseCase(get()) }
        factory { LoadPlayerRatingsUseCase(get()) }

        // Availability UseCases
        factory { StartAvailabilityAsHostUseCase(get()) }
        factory { SubmitAvailabilityVoteUseCase(get()) }
        factory { EndAvailabilityAsHostUseCase(get()) }
        factory { HasUserVotedAvailabilityUseCase(get()) }
        factory { LoadCurrentUserAvailabilityVoteUseCase(get()) }
        factory { IsCurrentUserHostAvailabilityUseCase(get()) }
        factory { ObserveAvailabilityStateUseCase(get()) }

        // POTD UseCases
        factory { StartPotdAsHostUseCase(get()) }
        factory { SubmitPotdVoteUseCase(get()) }
        factory { ObservePotdStateUseCase(get()) }
        factory { EndPotdAsHostUseCase(get()) }
        factory { HasUserVotedPotdUseCase(get()) }
        factory { IsCurrentUserHostPotdUseCase(get()) }
        factory { LoadCurrentPotdWinnerUseCase(get()) }
        factory { LoadPlayerPotdTitlesCountUseCase(get()) }

        // Feedback UseCases
        factory { SubmitAppFeedbackUseCase(get()) }

        // ViewModels
        factory {
            AppConfigViewModel(
                appConfigService = get(),
            )
        }
        factory {
            LoginViewModel(
                loginRepository = get(),
                clubStatsRepository = get(),
                appConfigService = get(),
            )
        }
        factory {
            AvailabilityViewModel(
                startAvailabilityAsHostUseCase = get(),
                submitAvailabilityVoteUseCase = get(),
                observeAvailabilityStateUseCase = get(),
                endAvailabilityAsHostUseCase = get(),
                hasUserVotedAvailabilityUseCase = get(),
                loadCurrentUserAvailabilityVoteUseCase = get(),
                isCurrentUserHostAvailabilityUseCase = get(),
            )
        }
        factory {
            TeamCalendarScreenViewModel(
                observeAvailabilityStateUseCase = get(),
                isCurrentUserHostAvailabilityUseCase = get(),
                observeTeamCalendarEventsUseCase = get(),
                createTeamCalendarEventUseCase = get(),
                deleteTeamCalendarEventUseCase = get(),
                toggleTeamCalendarReactionUseCase = get(),
                submitAvailabilityVoteUseCase = get(),
            )
        }
        factory {
            PollViewModel(
                startPollAsHostUseCase = get(),
                submitRatingsUseCase = get(),
                observePollStateUseCase = get(),
                endPollUseCase = get(),
                resetAllRatingsAsHostUseCase = get(),
                hasUserVotedUseCase = get(),
                isCurrentUserHostUseCase = get(),
            )
        }
        factory {
            SurveyScreenViewModel(
                loginRepository = get(),
                submitRatingsUseCase = get(),
                observePollStateUseCase = get(),
                endPollUseCase = get(),
                hasUserVotedUseCase = get(),
                isCurrentUserHostUseCase = get(),
            )
        }
        factory {
            SummaryViewModel(
                loadCurrentPollSummaryUseCase = get(),
                loadCurrentPotdWinnerUseCase = get(),
            )
        }
        factory { params ->
            HomeViewModel(
                playerName = params.get(),
                loadPlayerRatingsUseCase = get(),
                clubStatsRepository = get(),
            )
        }
        factory { params ->
            PlayerRatingsDetailViewModel(
                playerName = params.get(),
                loadPlayerRatingsUseCase = get(),
                loadPlayerPotdTitlesCountUseCase = get(),
            )
        }
        factory {
            PotdViewModel(
                startPotdAsHostUseCase = get(),
                submitPotdVoteUseCase = get(),
                observePotdStateUseCase = get(),
                endPotdAsHostUseCase = get(),
                hasUserVotedPotdUseCase = get(),
                isCurrentUserHostPotdUseCase = get(),
            )
        }
        factory {
            ClubStatsViewModel(
                repository = get(),
            )
        }
        factory { params ->
            HostPasswordOverviewViewModel(
                selectedClubKey = params[0] as String,
                players = params[1] as List<String>,
                currentPlayerName = params[2] as String,
                clubStatsRepository = get(),
            )
        }
        factory {
            FeedbackScreenViewModel(
                settings = get(),
                submitAppFeedbackUseCase = get(),
            )
        }
        factory { params ->
            PlayerDetailViewModel(
                playerName = params.get(),
                repository = get(),
            )
        }
        // Onboarding
        factory { AppTourViewModel(settings = get()) }
        factory { PrivacyConsentViewModel(settings = get()) }
        factory { SettingsScreenViewModel(settings = get()) }
        // What's New after Update
        factory { NewInTheAppViewModel(settings = get()) }
    }
