package com.example.ofcapp.di

import com.example.ofcapp.auth.FirebaseLoginRepository
import com.example.ofcapp.auth.PlayerRosterCache
import com.example.ofcapp.config.AppConfigService
import com.example.ofcapp.config.AppConfigViewModel
import com.example.ofcapp.config.FirebaseAppConfigService
import com.example.ofcapp.core.data.network.FirebaseCallableClient
import com.example.ofcapp.data.repository.auth.DomainLoginRepository
import com.example.ofcapp.data.repository.config.DomainAppConfigRepository
import com.example.ofcapp.data.repository.feedback.DomainFeedbackRepository
import com.example.ofcapp.data.repository.lineup.FirestoreLineupRepository
import com.example.ofcapp.data.repository.registerteam.TeamRegistrationSuccessHandlerAdapter
import com.example.ofcapp.data.repository.teamcalendar.DomainTeamCalendarRepository
import com.example.ofcapp.demo.DemoCalendarRepository
import com.example.ofcapp.demo.DemoClubStatsRepository
import com.example.ofcapp.demo.DemoLoginRepository
import com.example.ofcapp.demo.DemoPollRepository
import com.example.ofcapp.demo.DemoPotdRepository
import com.example.ofcapp.demo.RoutedCalendarRepository
import com.example.ofcapp.demo.RoutedPollRepository
import com.example.ofcapp.demo.RoutedPotdRepository
import com.example.ofcapp.domain.repository.LineupRepository
import com.example.ofcapp.domain.repository.TeamRegistrationSuccessHandler
import com.example.ofcapp.domain.time.CalendarDateProvider
import com.example.ofcapp.domain.time.SystemCalendarDateProvider
import com.example.ofcapp.feature.account.data.FirebasePersonalAccountRepository
import com.example.ofcapp.feature.account.domain.PersonalAccountRepository
import com.example.ofcapp.feature.account.presentation.PersonalAccountViewModel
import com.example.ofcapp.feature.clubstats.data.repository.ClubStatsDataSource
import com.example.ofcapp.feature.clubstats.data.repository.ClubStatsRepositoryAdapter
import com.example.ofcapp.feature.clubstats.data.repository.EaClubStatsRepository
import com.example.ofcapp.feature.clubstats.data.repository.EaPlayerMatchHistoryRepository
import com.example.ofcapp.feature.clubstats.data.repository.FirestoreFavoriteMatchSubscriptionsRepository
import com.example.ofcapp.feature.clubstats.data.repository.SettingsRecentClubsRepository
import com.example.ofcapp.feature.clubstats.domain.repository.ClubPublicLineupRepository
import com.example.ofcapp.feature.clubstats.domain.repository.FavoriteMatchSubscriptionsRepository
import com.example.ofcapp.feature.clubstats.domain.repository.PlayerMatchHistoryRepository
import com.example.ofcapp.feature.clubstats.domain.repository.RecentClubsRepository
import com.example.ofcapp.feature.clubstats.presentation.ClubStatsViewModel
import com.example.ofcapp.feature.clubstats.presentation.details.ClubDetailsViewModel
import com.example.ofcapp.feature.clubstats.presentation.search.ClubSearchViewModel
import com.example.ofcapp.feature.poll.data.repository.FirestorePollRepository
import com.example.ofcapp.feature.poll.data.repository.FirestorePotdRepository
import com.example.ofcapp.feature.poll.presentation.PollViewModel
import com.example.ofcapp.feature.poll.presentation.playeroftheday.PotdViewModel
import com.example.ofcapp.feature.team.data.FirebaseTeamInvitationRepository
import com.example.ofcapp.feature.team.data.FirebaseTeamManagementRepository
import com.example.ofcapp.feature.team.data.FirebaseTeamRegistrationRepository
import com.example.ofcapp.feature.team.data.FirestoreTeamMembershipRepository
import com.example.ofcapp.feature.team.data.SettingsActiveTeamRepository
import com.example.ofcapp.feature.team.domain.invitation.TeamInvitationRepository
import com.example.ofcapp.feature.team.domain.management.TeamManagementRepository
import com.example.ofcapp.feature.team.domain.membership.ActiveTeamRepository
import com.example.ofcapp.feature.team.domain.membership.TeamMembershipRepository
import com.example.ofcapp.feature.team.domain.membership.VerifiedAccountCheck
import com.example.ofcapp.feature.team.domain.registration.EaClubDirectory
import com.example.ofcapp.feature.team.domain.registration.PersonalTeamRegistrationRepository
import com.example.ofcapp.feature.team.presentation.details.TeamDetailsViewModel
import com.example.ofcapp.feature.team.presentation.hub.TeamHubViewModel
import com.example.ofcapp.feature.team.presentation.invitation.RedeemInvitationViewModel
import com.example.ofcapp.feature.team.presentation.invitation.TeamInvitationsViewModel
import com.example.ofcapp.feature.team.presentation.registration.TeamRegistrationViewModel
import com.example.ofcapp.presentation.feedback.FeedbackScreenViewModel
import com.example.ofcapp.presentation.home.HomeViewModel
import com.example.ofcapp.presentation.lineup.LineupViewModel
import com.example.ofcapp.presentation.login.LoginViewModel
import com.example.ofcapp.presentation.login.register.RegisterTeamScreenViewModel
import com.example.ofcapp.presentation.onboarding.AppTourViewModel
import com.example.ofcapp.presentation.onboarding.googleanalytics.PrivacyConsentViewModel
import com.example.ofcapp.presentation.settings.SettingsScreenViewModel
import com.example.ofcapp.presentation.settings.hostpasswordoverview.HostPasswordOverviewViewModel
import com.example.ofcapp.presentation.summary.SummaryViewModel
import com.example.ofcapp.presentation.summary.details.PlayerRatingsDetailViewModel
import com.example.ofcapp.presentation.survey.SurveyScreenViewModel
import com.example.ofcapp.presentation.teamcalendar.TeamCalendarScreenViewModel
import com.example.ofcapp.presentation.whatsnew.NewInTheAppViewModel
import com.russhwolf.settings.Settings
import io.ktor.client.HttpClient
import org.koin.core.module.Module
import org.koin.dsl.module
import com.example.ofcapp.data.repository.registerteam.TeamRegistrationRepository as DataTeamRegistrationRepository
import com.example.ofcapp.domain.repository.AppConfigRepository as DomainAppConfigRepositoryContract
import com.example.ofcapp.domain.repository.FeedbackRepository as DomainFeedbackRepositoryContract
import com.example.ofcapp.domain.repository.LoginRepository as DomainLoginRepositoryContract
import com.example.ofcapp.domain.repository.TeamCalendarRepository as DomainTeamCalendarRepositoryContract
import com.example.ofcapp.domain.repository.TeamRegistrationRepository as DomainTeamRegistrationRepositoryContract
import com.example.ofcapp.domain.usecase.config.CheckAppStatusUseCase as DomainCheckAppStatusUseCase
import com.example.ofcapp.domain.usecase.config.LoadDynamicClubConfigUseCase as DomainLoadDynamicClubConfigUseCase
import com.example.ofcapp.domain.usecase.feedback.SubmitAppFeedbackUseCase as DomainSubmitAppFeedbackUseCase
import com.example.ofcapp.domain.usecase.home.LoadHomeDashboardUseCase as DomainLoadHomeDashboardUseCase
import com.example.ofcapp.domain.usecase.login.LoginUseCase as DomainLoginUseCase
import com.example.ofcapp.domain.usecase.login.LogoutUseCase as DomainLogoutUseCase
import com.example.ofcapp.domain.usecase.login.RestoreSessionUseCase as DomainRestoreSessionUseCase
import com.example.ofcapp.domain.usecase.registerteam.RegisterTeamUseCase as DomainRegisterTeamUseCase
import com.example.ofcapp.domain.usecase.teamcalendar.BuildCalendarExportUseCase as DomainBuildCalendarExportUseCase
import com.example.ofcapp.domain.usecase.teamcalendar.CreateTeamCalendarEventUseCase as DomainCreateTeamCalendarEventUseCase
import com.example.ofcapp.domain.usecase.teamcalendar.DeleteTeamCalendarEventUseCase as DomainDeleteTeamCalendarEventUseCase
import com.example.ofcapp.domain.usecase.teamcalendar.ObserveTeamCalendarEventsUseCase as DomainObserveTeamCalendarEventsUseCase
import com.example.ofcapp.domain.usecase.teamcalendar.ToggleTeamCalendarReactionUseCase as DomainToggleTeamCalendarReactionUseCase
import com.example.ofcapp.feature.clubstats.domain.repository.ClubStatsRepository as DomainClubStatsRepositoryContract
import com.example.ofcapp.feature.clubstats.domain.usecase.LoadClubPlayerNamesUseCase as DomainLoadClubPlayerNamesUseCase
import com.example.ofcapp.feature.clubstats.domain.usecase.LoadClubPlayerStatsUseCase as DomainLoadClubPlayerStatsUseCase
import com.example.ofcapp.feature.clubstats.domain.usecase.LoadClubRecentResultsUseCase as DomainLoadClubRecentResultsUseCase
import com.example.ofcapp.feature.clubstats.domain.usecase.LoadClubStatsUseCase as DomainLoadClubStatsUseCase
import com.example.ofcapp.feature.clubstats.domain.usecase.LoadRecentPlayerMatchStatsUseCase as DomainLoadRecentPlayerMatchStatsUseCase
import com.example.ofcapp.feature.clubstats.domain.usecase.SearchClubsUseCase as DomainSearchClubsUseCase
import com.example.ofcapp.feature.poll.domain.repository.PollRepository as DomainPollRepositoryContract
import com.example.ofcapp.feature.poll.domain.repository.PotdRepository as DomainPotdRepositoryContract
import com.example.ofcapp.feature.poll.domain.usecase.poll.EndPollUseCase as DomainEndPollUseCase
import com.example.ofcapp.feature.poll.domain.usecase.poll.HasUserVotedUseCase as DomainHasUserVotedUseCase
import com.example.ofcapp.feature.poll.domain.usecase.poll.IsCurrentUserHostUseCase as DomainIsCurrentUserHostUseCase
import com.example.ofcapp.feature.poll.domain.usecase.poll.LoadCurrentPollSummaryUseCase as DomainLoadCurrentPollSummaryUseCase
import com.example.ofcapp.feature.poll.domain.usecase.poll.LoadPlayerRatingsUseCase as DomainLoadPlayerRatingsUseCase
import com.example.ofcapp.feature.poll.domain.usecase.poll.ObservePollStateUseCase as DomainObservePollStateUseCase
import com.example.ofcapp.feature.poll.domain.usecase.poll.ResetAllRatingsAsHostUseCase as DomainResetAllRatingsAsHostUseCase
import com.example.ofcapp.feature.poll.domain.usecase.poll.StartPollAsHostUseCase as DomainStartPollAsHostUseCase
import com.example.ofcapp.feature.poll.domain.usecase.poll.SubmitRatingsUseCase as DomainSubmitRatingsUseCase
import com.example.ofcapp.feature.poll.domain.usecase.potd.EndPotdAsHostUseCase as DomainEndPotdAsHostUseCase
import com.example.ofcapp.feature.poll.domain.usecase.potd.HasUserVotedPotdUseCase as DomainHasUserVotedPotdUseCase
import com.example.ofcapp.feature.poll.domain.usecase.potd.IsCurrentUserHostPotdUseCase as DomainIsCurrentUserHostPotdUseCase
import com.example.ofcapp.feature.poll.domain.usecase.potd.LoadCurrentPotdWinnerUseCase as DomainLoadCurrentPotdWinnerUseCase
import com.example.ofcapp.feature.poll.domain.usecase.potd.LoadPlayerPotdTitlesCountUseCase as DomainLoadPlayerPotdTitlesCountUseCase
import com.example.ofcapp.feature.poll.domain.usecase.potd.ObservePotdStateUseCase as DomainObservePotdStateUseCase
import com.example.ofcapp.feature.poll.domain.usecase.potd.StartPotdAsHostUseCase as DomainStartPotdAsHostUseCase
import com.example.ofcapp.feature.poll.domain.usecase.potd.SubmitPotdVoteUseCase as DomainSubmitPotdVoteUseCase

val appModule: Module =
    module {
        // Persistenter Key-Value-Speicher (SharedPrefs / NSUserDefaults / Preferences)
        single<Settings> { Settings() }
        single { PlayerRosterCache(settings = get()) }
        single { HttpClient() }

        // Repositories
        single<PersonalAccountRepository> { FirebasePersonalAccountRepository() }
        single { FirebaseCallableClient(httpClient = get()) }
        single<PersonalTeamRegistrationRepository> { FirebaseTeamRegistrationRepository(callable = get()) }
        single<TeamMembershipRepository> { FirestoreTeamMembershipRepository() }
        single<TeamInvitationRepository> { FirebaseTeamInvitationRepository(callable = get()) }
        single<TeamManagementRepository> { FirebaseTeamManagementRepository(callable = get()) }
        single<ActiveTeamRepository> { SettingsActiveTeamRepository(settings = get(), memberships = get()) }
        factory<VerifiedAccountCheck> {
            val accounts = get<PersonalAccountRepository>()
            VerifiedAccountCheck { accounts.currentAccount(refresh = true).getOrNull()?.isEmailVerified == true }
        }
        factory<EaClubDirectory> {
            ClubStatsEaClubDirectory(
                searchClubs = get<DomainSearchClubsUseCase>(),
                loadPlayerNames = get<DomainLoadClubPlayerNamesUseCase>(),
            )
        }
        single<com.example.ofcapp.auth.LoginRepository> { DemoLoginRepository(FirebaseLoginRepository()) }
        single<DomainLoginRepositoryContract> { DomainLoginRepository(legacyRepository = get<com.example.ofcapp.auth.LoginRepository>()) }
        single<AppConfigService> { FirebaseAppConfigService() }
        single<DomainAppConfigRepositoryContract> { DomainAppConfigRepository(legacyService = get<AppConfigService>()) }
        single<DomainPollRepositoryContract> { RoutedPollRepository(FirestorePollRepository(), DemoPollRepository()) }
        single<DomainPotdRepositoryContract> { RoutedPotdRepository(FirestorePotdRepository(), DemoPotdRepository()) }
        single<DomainFeedbackRepositoryContract> { DomainFeedbackRepository() }
        single<ClubStatsDataSource> { DemoClubStatsRepository(EaClubStatsRepository(httpClient = get())) }
        single<PlayerMatchHistoryRepository> { EaPlayerMatchHistoryRepository(get<DomainClubStatsRepositoryContract>()) }
        single<RecentClubsRepository> { SettingsRecentClubsRepository(settings = get()) }
        single<FavoriteMatchSubscriptionsRepository> { FirestoreFavoriteMatchSubscriptionsRepository(recentClubsRepository = get()) }
        single<DomainTeamRegistrationRepositoryContract> { DataTeamRegistrationRepository() }
        single<TeamRegistrationSuccessHandler> { TeamRegistrationSuccessHandlerAdapter() }
        single<DomainClubStatsRepositoryContract> {
            ClubStatsRepositoryAdapter(
                dataSource = get<ClubStatsDataSource>(),
            )
        }
        single<DomainTeamCalendarRepositoryContract> {
            RoutedCalendarRepository(DomainTeamCalendarRepository(loginRepository = get<DomainLoginRepositoryContract>()), DemoCalendarRepository())
        }
        single<CalendarDateProvider> { SystemCalendarDateProvider }
        single { FirestoreLineupRepository() }
        single<LineupRepository> { get<FirestoreLineupRepository>() }
        single<ClubPublicLineupRepository> { get<FirestoreLineupRepository>() }

        // Domain UseCases (new clean architecture path)
        factory { DomainRestoreSessionUseCase(get()) }
        factory { DomainLoginUseCase(get()) }
        factory { DomainLogoutUseCase(get()) }
        factory { DomainCheckAppStatusUseCase(get()) }
        factory { DomainLoadDynamicClubConfigUseCase(get()) }
        factory { DomainStartPollAsHostUseCase(get()) }
        factory { DomainSubmitRatingsUseCase(get()) }
        factory { DomainObservePollStateUseCase(get()) }
        factory { DomainEndPollUseCase(get()) }
        factory { DomainResetAllRatingsAsHostUseCase(get()) }
        factory { DomainHasUserVotedUseCase(get()) }
        factory { DomainIsCurrentUserHostUseCase(get()) }
        factory { DomainLoadCurrentPollSummaryUseCase(get()) }
        factory { DomainLoadPlayerRatingsUseCase(get()) }
        factory { DomainStartPotdAsHostUseCase(get()) }
        factory { DomainSubmitPotdVoteUseCase(get()) }
        factory { DomainObservePotdStateUseCase(get()) }
        factory { DomainEndPotdAsHostUseCase(get()) }
        factory { DomainHasUserVotedPotdUseCase(get()) }
        factory { DomainIsCurrentUserHostPotdUseCase(get()) }
        factory { DomainLoadCurrentPotdWinnerUseCase(get()) }
        factory { DomainLoadPlayerPotdTitlesCountUseCase(get()) }
        factory { DomainSubmitAppFeedbackUseCase(get()) }
        factory { DomainLoadClubStatsUseCase(get()) }
        factory { DomainLoadClubRecentResultsUseCase(get()) }
        factory { DomainLoadRecentPlayerMatchStatsUseCase(get()) }
        factory { DomainLoadClubPlayerNamesUseCase(get()) }
        factory { DomainLoadClubPlayerStatsUseCase(get()) }
        factory { DomainSearchClubsUseCase(get()) }
        factory { DomainObserveTeamCalendarEventsUseCase(get()) }
        factory { DomainCreateTeamCalendarEventUseCase(get()) }
        factory { DomainDeleteTeamCalendarEventUseCase(get()) }
        factory { DomainToggleTeamCalendarReactionUseCase(get()) }
        factory { DomainBuildCalendarExportUseCase() }
        factory { DomainLoadHomeDashboardUseCase(get(), get(), get(), get()) }
        factory { DomainRegisterTeamUseCase(get(), get()) }

        // ViewModels
        factory { PersonalAccountViewModel(repository = get()) }
        factory { TeamRegistrationViewModel(directory = get(), repository = get()) }
        factory { TeamHubViewModel(memberships = get(), activeTeam = get()) }
        factory { TeamDetailsViewModel(repository = get(), activeTeam = get()) }
        factory { TeamInvitationsViewModel(repository = get()) }
        factory { RedeemInvitationViewModel(repository = get(), accountCheck = get()) }
        factory {
            AppConfigViewModel(
                checkAppStatusUseCase = get<DomainCheckAppStatusUseCase>(),
            )
        }
        factory {
            LoginViewModel(
                restoreSessionUseCase = get<DomainRestoreSessionUseCase>(),
                loginUseCase = get<DomainLoginUseCase>(),
                logoutUseCase = get<DomainLogoutUseCase>(),
                clubStatsRepository = get(),
                loadDynamicClubConfigUseCase = get<DomainLoadDynamicClubConfigUseCase>(),
                playerRosterCache = get(),
            )
        }
        factory {
            RegisterTeamScreenViewModel(
                searchClubsUseCase = get<DomainSearchClubsUseCase>(),
                loadClubPlayerNamesUseCase = get<DomainLoadClubPlayerNamesUseCase>(),
                registerTeamUseCase = get<DomainRegisterTeamUseCase>(),
                playerRosterCache = get(),
            )
        }
        factory {
            TeamCalendarScreenViewModel(
                restoreSessionUseCase = get<DomainRestoreSessionUseCase>(),
                observeTeamCalendarEventsUseCase = get<DomainObserveTeamCalendarEventsUseCase>(),
                createTeamCalendarEventUseCase = get<DomainCreateTeamCalendarEventUseCase>(),
                deleteTeamCalendarEventUseCase = get<DomainDeleteTeamCalendarEventUseCase>(),
                toggleTeamCalendarReactionUseCase = get<DomainToggleTeamCalendarReactionUseCase>(),
                buildCalendarExportUseCase = get<DomainBuildCalendarExportUseCase>(),
                calendarDateProvider = get(),
            )
        }
        factory {
            PollViewModel(
                restoreSessionUseCase = get<DomainRestoreSessionUseCase>(),
                startPollAsHostUseCase = get<DomainStartPollAsHostUseCase>(),
                submitRatingsUseCase = get<DomainSubmitRatingsUseCase>(),
                observePollStateUseCase = get<DomainObservePollStateUseCase>(),
                endPollUseCase = get<DomainEndPollUseCase>(),
                resetAllRatingsAsHostUseCase = get<DomainResetAllRatingsAsHostUseCase>(),
                hasUserVotedUseCase = get<DomainHasUserVotedUseCase>(),
                isCurrentUserHostUseCase = get<DomainIsCurrentUserHostUseCase>(),
            )
        }
        factory {
            SurveyScreenViewModel(
                restoreSessionUseCase = get<DomainRestoreSessionUseCase>(),
                submitRatingsUseCase = get<DomainSubmitRatingsUseCase>(),
                observePollStateUseCase = get<DomainObservePollStateUseCase>(),
                endPollUseCase = get<DomainEndPollUseCase>(),
                hasUserVotedUseCase = get<DomainHasUserVotedUseCase>(),
                isCurrentUserHostUseCase = get<DomainIsCurrentUserHostUseCase>(),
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
                loadHomeDashboardUseCase = get<DomainLoadHomeDashboardUseCase>(),
            )
        }
        factory { params ->
            PlayerRatingsDetailViewModel(
                playerName = params.get(),
                loadPlayerRatingsUseCase = get<DomainLoadPlayerRatingsUseCase>(),
                loadPlayerPotdTitlesCountUseCase = get<DomainLoadPlayerPotdTitlesCountUseCase>(),
                loadRecentPlayerMatchStatsUseCase = get<DomainLoadRecentPlayerMatchStatsUseCase>(),
            )
        }
        factory {
            PotdViewModel(
                restoreSessionUseCase = get<DomainRestoreSessionUseCase>(),
                startPotdAsHostUseCase = get<DomainStartPotdAsHostUseCase>(),
                submitPotdVoteUseCase = get<DomainSubmitPotdVoteUseCase>(),
                observePotdStateUseCase = get<DomainObservePotdStateUseCase>(),
                endPotdAsHostUseCase = get<DomainEndPotdAsHostUseCase>(),
                hasUserVotedPotdUseCase = get<DomainHasUserVotedPotdUseCase>(),
                isCurrentUserHostPotdUseCase = get<DomainIsCurrentUserHostPotdUseCase>(),
            )
        }
        factory {
            ClubStatsViewModel(
                repository = get(),
                loadPlayerRatingsUseCase = get<DomainLoadPlayerRatingsUseCase>(),
                loadRecentPlayerMatchStatsUseCase = get<DomainLoadRecentPlayerMatchStatsUseCase>(),
            )
        }
        factory { LineupViewModel(repository = get()) }
        factory { ClubSearchViewModel(repository = get(), recentClubsRepository = get(), matchSubscriptionsRepository = get()) }
        factory { params ->
            ClubDetailsViewModel(
                club = params.get(),
                repository = get(),
                loadRecentPlayerMatchStatsUseCase = get<DomainLoadRecentPlayerMatchStatsUseCase>(),
                lineupRepository = get(),
            )
        }
        factory { params ->
            HostPasswordOverviewViewModel(
                selectedClubKey = params[0] as String,
                clubStatsRepository = get(),
            )
        }
        factory {
            FeedbackScreenViewModel(
                settings = get(),
                submitAppFeedbackUseCase = get(),
            )
        }
        // Onboarding
        factory { AppTourViewModel(settings = get()) }
        factory { PrivacyConsentViewModel(settings = get()) }
        factory { SettingsScreenViewModel(settings = get()) }
        // What's New after Update
        factory { NewInTheAppViewModel(settings = get()) }
    }
