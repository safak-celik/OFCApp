package com.example.clubsrating.di

import com.example.clubsrating.application.PersonalTeamSessions
import com.example.clubsrating.application.TeamSessionViewModel
import com.example.clubsrating.config.AppConfigService
import com.example.clubsrating.config.AppConfigViewModel
import com.example.clubsrating.config.FirebaseAppConfigService
import com.example.clubsrating.config.getDisplayAppVersionName
import com.example.clubsrating.core.data.network.FirebaseCallableClient
import com.example.clubsrating.data.repository.auth.SessionStoreLoginRepository
import com.example.clubsrating.data.repository.config.DomainAppConfigRepository
import com.example.clubsrating.data.repository.feedback.DomainFeedbackRepository
import com.example.clubsrating.data.repository.lineup.FirestoreLineupRepository
import com.example.clubsrating.data.repository.teamcalendar.DomainTeamCalendarRepository
import com.example.clubsrating.domain.repository.LineupRepository
import com.example.clubsrating.domain.time.CalendarDateProvider
import com.example.clubsrating.domain.time.SystemCalendarDateProvider
import com.example.clubsrating.domain.usecase.config.CheckForceUpdateUseCase
import com.example.clubsrating.feature.account.data.FirebaseAccountDeletionRepository
import com.example.clubsrating.feature.account.data.FirebasePersonalAccountRepository
import com.example.clubsrating.feature.account.domain.AccountDeletionRepository
import com.example.clubsrating.feature.account.domain.PersonalAccountRepository
import com.example.clubsrating.feature.account.domain.usecase.LinkProviderUseCase
import com.example.clubsrating.feature.account.domain.usecase.RegisterWithPasswordUseCase
import com.example.clubsrating.feature.account.domain.usecase.SignInWithProviderUseCase
import com.example.clubsrating.feature.account.domain.usecase.ValidateAccountInputUseCase
import com.example.clubsrating.feature.account.presentation.PersonalAccountViewModel
import com.example.clubsrating.feature.account.presentation.deletion.AccountDeletionViewModel
import com.example.clubsrating.feature.clubstats.data.repository.ClubStatsDataSource
import com.example.clubsrating.feature.clubstats.data.repository.ClubStatsRepositoryAdapter
import com.example.clubsrating.feature.clubstats.data.repository.EaClubStatsRepository
import com.example.clubsrating.feature.clubstats.data.repository.EaPlayerMatchHistoryRepository
import com.example.clubsrating.feature.clubstats.data.repository.FirestoreFavoriteMatchSubscriptionsRepository
import com.example.clubsrating.feature.clubstats.data.repository.SettingsRecentClubsRepository
import com.example.clubsrating.feature.clubstats.domain.repository.ClubPublicLineupRepository
import com.example.clubsrating.feature.clubstats.domain.repository.FavoriteMatchSubscriptionsRepository
import com.example.clubsrating.feature.clubstats.domain.repository.PlayerMatchHistoryRepository
import com.example.clubsrating.feature.clubstats.domain.repository.RecentClubsRepository
import com.example.clubsrating.feature.clubstats.presentation.ClubStatsViewModel
import com.example.clubsrating.feature.clubstats.presentation.details.ClubDetailsViewModel
import com.example.clubsrating.feature.clubstats.presentation.search.ClubSearchViewModel
import com.example.clubsrating.feature.guidedtour.data.SettingsGuidedTourRepository
import com.example.clubsrating.feature.guidedtour.domain.GuidedTourRepository
import com.example.clubsrating.feature.guidedtour.presentation.GuidedTourViewModel
import com.example.clubsrating.feature.poll.data.repository.FirestorePollRepository
import com.example.clubsrating.feature.poll.data.repository.FirestorePotdRepository
import com.example.clubsrating.feature.poll.data.repository.FirestoreRegisteredPlayersRefresher
import com.example.clubsrating.feature.poll.data.repository.SettingsRatingDraftRepository
import com.example.clubsrating.feature.poll.domain.repository.RatingDraftRepository
import com.example.clubsrating.feature.poll.domain.repository.RegisteredPlayersRefresher
import com.example.clubsrating.feature.poll.presentation.PollViewModel
import com.example.clubsrating.feature.poll.presentation.playeroftheday.PotdViewModel
import com.example.clubsrating.feature.team.data.FirebaseTeamInvitationRepository
import com.example.clubsrating.feature.team.data.FirebaseTeamManagementRepository
import com.example.clubsrating.feature.team.data.FirebaseTeamRegistrationRepository
import com.example.clubsrating.feature.team.data.FirestoreTeamMembershipRepository
import com.example.clubsrating.feature.team.data.SettingsActiveTeamRepository
import com.example.clubsrating.feature.team.data.SettingsEaRosterCache
import com.example.clubsrating.feature.team.domain.invitation.TeamInvitationRepository
import com.example.clubsrating.feature.team.domain.management.TeamManagementRepository
import com.example.clubsrating.feature.team.domain.membership.ActiveTeamRepository
import com.example.clubsrating.feature.team.domain.membership.LoadEaRosterUseCase
import com.example.clubsrating.feature.team.domain.membership.TeamMembershipRepository
import com.example.clubsrating.feature.team.domain.membership.VerifiedAccountCheck
import com.example.clubsrating.feature.team.domain.registration.EaClubDirectory
import com.example.clubsrating.feature.team.domain.registration.PersonalTeamRegistrationRepository
import com.example.clubsrating.feature.team.presentation.details.TeamDetailsViewModel
import com.example.clubsrating.feature.team.presentation.hub.TeamHubViewModel
import com.example.clubsrating.feature.team.presentation.invitation.RedeemInvitationViewModel
import com.example.clubsrating.feature.team.presentation.invitation.TeamInvitationsViewModel
import com.example.clubsrating.feature.team.presentation.registration.TeamRegistrationViewModel
import com.example.clubsrating.presentation.feedback.FeedbackScreenViewModel
import com.example.clubsrating.presentation.home.HomeViewModel
import com.example.clubsrating.presentation.lineup.LineupViewModel
import com.example.clubsrating.presentation.onboarding.AppTourViewModel
import com.example.clubsrating.presentation.onboarding.googleanalytics.PrivacyConsentViewModel
import com.example.clubsrating.presentation.settings.SettingsScreenViewModel
import com.example.clubsrating.presentation.summary.SummaryViewModel
import com.example.clubsrating.presentation.summary.details.PlayerRatingsDetailViewModel
import com.example.clubsrating.presentation.survey.SurveyScreenViewModel
import com.example.clubsrating.presentation.teamcalendar.TeamCalendarScreenViewModel
import com.example.clubsrating.presentation.whatsnew.NewInTheAppViewModel
import com.russhwolf.settings.Settings
import io.ktor.client.HttpClient
import org.koin.core.module.Module
import org.koin.dsl.module
import com.example.clubsrating.domain.repository.AppConfigRepository as DomainAppConfigRepositoryContract
import com.example.clubsrating.domain.repository.FeedbackRepository as DomainFeedbackRepositoryContract
import com.example.clubsrating.domain.repository.LoginRepository as DomainLoginRepositoryContract
import com.example.clubsrating.domain.repository.TeamCalendarRepository as DomainTeamCalendarRepositoryContract
import com.example.clubsrating.domain.usecase.config.CheckAppStatusUseCase as DomainCheckAppStatusUseCase
import com.example.clubsrating.domain.usecase.config.LoadDynamicClubConfigUseCase as DomainLoadDynamicClubConfigUseCase
import com.example.clubsrating.domain.usecase.feedback.SubmitAppFeedbackUseCase as DomainSubmitAppFeedbackUseCase
import com.example.clubsrating.domain.usecase.home.LoadHomeDashboardUseCase as DomainLoadHomeDashboardUseCase
import com.example.clubsrating.domain.usecase.login.RestoreSessionUseCase as DomainRestoreSessionUseCase
import com.example.clubsrating.domain.usecase.teamcalendar.BuildCalendarExportUseCase as DomainBuildCalendarExportUseCase
import com.example.clubsrating.domain.usecase.teamcalendar.CreateTeamCalendarEventUseCase as DomainCreateTeamCalendarEventUseCase
import com.example.clubsrating.domain.usecase.teamcalendar.DeleteTeamCalendarEventUseCase as DomainDeleteTeamCalendarEventUseCase
import com.example.clubsrating.domain.usecase.teamcalendar.ObserveTeamCalendarEventsUseCase as DomainObserveTeamCalendarEventsUseCase
import com.example.clubsrating.domain.usecase.teamcalendar.ToggleTeamCalendarReactionUseCase as DomainToggleTeamCalendarReactionUseCase
import com.example.clubsrating.feature.clubstats.domain.repository.ClubStatsRepository as DomainClubStatsRepositoryContract
import com.example.clubsrating.feature.clubstats.domain.usecase.LoadClubPlayerNamesUseCase as DomainLoadClubPlayerNamesUseCase
import com.example.clubsrating.feature.clubstats.domain.usecase.LoadClubPlayerStatsUseCase as DomainLoadClubPlayerStatsUseCase
import com.example.clubsrating.feature.clubstats.domain.usecase.LoadClubRecentResultsUseCase as DomainLoadClubRecentResultsUseCase
import com.example.clubsrating.feature.clubstats.domain.usecase.LoadClubStatsUseCase as DomainLoadClubStatsUseCase
import com.example.clubsrating.feature.clubstats.domain.usecase.LoadRecentPlayerMatchStatsUseCase as DomainLoadRecentPlayerMatchStatsUseCase
import com.example.clubsrating.feature.clubstats.domain.usecase.SearchClubsUseCase as DomainSearchClubsUseCase
import com.example.clubsrating.feature.poll.domain.repository.PollRepository as DomainPollRepositoryContract
import com.example.clubsrating.feature.poll.domain.repository.PotdRepository as DomainPotdRepositoryContract
import com.example.clubsrating.feature.poll.domain.usecase.poll.EndPollUseCase as DomainEndPollUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.HasUserVotedUseCase as DomainHasUserVotedUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.IsCurrentUserHostUseCase as DomainIsCurrentUserHostUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.LoadPlayerRatingsUseCase as DomainLoadPlayerRatingsUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.ObservePollResultsUseCase as DomainObservePollResultsUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.ObservePollStateUseCase as DomainObservePollStateUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.ResetAllRatingsAsHostUseCase as DomainResetAllRatingsAsHostUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.StartPollAsHostUseCase as DomainStartPollAsHostUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.SubmitRatingsUseCase as DomainSubmitRatingsUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.EndPotdAsHostUseCase as DomainEndPotdAsHostUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.HasUserVotedPotdUseCase as DomainHasUserVotedPotdUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.IsCurrentUserHostPotdUseCase as DomainIsCurrentUserHostPotdUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.LoadPlayerPotdTitlesCountUseCase as DomainLoadPlayerPotdTitlesCountUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.ObserveCurrentPotdWinnerUseCase as DomainObserveCurrentPotdWinnerUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.ObservePotdStateUseCase as DomainObservePotdStateUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.StartPotdAsHostUseCase as DomainStartPotdAsHostUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.SubmitPotdVoteUseCase as DomainSubmitPotdVoteUseCase

val appModule: Module =
    module {
        // Persistenter Key-Value-Speicher (SharedPrefs / NSUserDefaults / Preferences)
        single<Settings> { Settings() }
        single { HttpClient() }

        // Repositories
        single<PersonalAccountRepository> { FirebasePersonalAccountRepository(callable = get()) }
        single { FirebaseCallableClient(httpClient = get()) }
        single<PersonalTeamRegistrationRepository> { FirebaseTeamRegistrationRepository(callable = get()) }
        single<TeamMembershipRepository> { FirestoreTeamMembershipRepository() }
        single<AccountDeletionRepository> { FirebaseAccountDeletionRepository(callable = get()) }
        single<TeamInvitationRepository> { FirebaseTeamInvitationRepository(callable = get()) }
        single<TeamManagementRepository> { FirebaseTeamManagementRepository(callable = get()) }
        single<ActiveTeamRepository> { SettingsActiveTeamRepository(settings = get(), memberships = get()) }
        factory { DomainLoadDynamicClubConfigUseCase(get()) }
        single {
            PersonalTeamSessions(
                activeTeam = get(),
                memberships = get(),
                loadDynamicClubConfig = get(),
                loadEaRoster = LoadEaRosterUseCase(directory = get(), cache = SettingsEaRosterCache(settings = get())),
            )
        }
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
        single<DomainLoginRepositoryContract> { SessionStoreLoginRepository() }
        single<AppConfigService> { FirebaseAppConfigService() }
        single<DomainAppConfigRepositoryContract> { DomainAppConfigRepository(legacyService = get<AppConfigService>()) }
        single<DomainPollRepositoryContract> { FirestorePollRepository() }
        single<DomainPotdRepositoryContract> { FirestorePotdRepository() }
        single<RegisteredPlayersRefresher> { FirestoreRegisteredPlayersRefresher() }
        single<DomainFeedbackRepositoryContract> { DomainFeedbackRepository() }
        single<ClubStatsDataSource> { EaClubStatsRepository(httpClient = get()) }
        single<PlayerMatchHistoryRepository> { EaPlayerMatchHistoryRepository(get<DomainClubStatsRepositoryContract>()) }
        single<RecentClubsRepository> { SettingsRecentClubsRepository(settings = get()) }
        single<FavoriteMatchSubscriptionsRepository> { FirestoreFavoriteMatchSubscriptionsRepository() }
        single<DomainClubStatsRepositoryContract> {
            ClubStatsRepositoryAdapter(
                dataSource = get<ClubStatsDataSource>(),
            )
        }
        single<DomainTeamCalendarRepositoryContract> {
            DomainTeamCalendarRepository(loginRepository = get<DomainLoginRepositoryContract>())
        }
        single<CalendarDateProvider> { SystemCalendarDateProvider }
        single { FirestoreLineupRepository() }
        single<LineupRepository> { get<FirestoreLineupRepository>() }
        single<ClubPublicLineupRepository> { get<FirestoreLineupRepository>() }

        // Domain UseCases (new clean architecture path)
        factory { DomainRestoreSessionUseCase(get()) }
        factory { DomainCheckAppStatusUseCase(get()) }
        factory { CheckForceUpdateUseCase(repository = get(), installedVersion = getDisplayAppVersionName()) }
        factory { DomainStartPollAsHostUseCase(get()) }
        factory { DomainSubmitRatingsUseCase(get()) }
        factory { DomainObservePollStateUseCase(get()) }
        factory { DomainEndPollUseCase(get()) }
        factory { DomainResetAllRatingsAsHostUseCase(get()) }
        factory { DomainHasUserVotedUseCase(get()) }
        factory { DomainIsCurrentUserHostUseCase(get()) }
        factory { DomainObservePollResultsUseCase(get()) }
        factory { DomainLoadPlayerRatingsUseCase(get()) }
        factory { DomainStartPotdAsHostUseCase(get()) }
        factory { DomainSubmitPotdVoteUseCase(get()) }
        factory { DomainObservePotdStateUseCase(get()) }
        factory { DomainEndPotdAsHostUseCase(get()) }
        factory { DomainHasUserVotedPotdUseCase(get()) }
        factory { DomainIsCurrentUserHostPotdUseCase(get()) }
        factory { DomainObserveCurrentPotdWinnerUseCase(get()) }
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

        // ViewModels
        factory { RegisterWithPasswordUseCase(repository = get()) }
        factory { SignInWithProviderUseCase(repository = get()) }
        factory { LinkProviderUseCase(repository = get()) }
        factory { ValidateAccountInputUseCase() }
        factory {
            PersonalAccountViewModel(
                repository = get(),
                deletion = get(),
                registerWithPassword = get(),
                signInWithProvider = get(),
                linkProvider = get(),
                validateInput = get(),
            )
        }
        factory { AccountDeletionViewModel(repository = get()) }
        factory { TeamRegistrationViewModel(directory = get(), repository = get(), activeTeam = get()) }
        factory { TeamHubViewModel(memberships = get(), activeTeam = get()) }
        factory {
            TeamSessionViewModel(
                personalTeamExit = get<PersonalTeamSessions>(),
                teamSwitcher = get<PersonalTeamSessions>(),
                squadRefresher = get<PersonalTeamSessions>(),
            )
        }
        factory { TeamDetailsViewModel(repository = get(), activeTeam = get()) }
        factory { TeamInvitationsViewModel(repository = get(), directory = get()) }
        factory { RedeemInvitationViewModel(repository = get(), accountCheck = get(), activeTeam = get()) }
        factory {
            AppConfigViewModel(
                checkAppStatusUseCase = get<DomainCheckAppStatusUseCase>(),
                checkForceUpdateUseCase = get(),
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
                registeredPlayersRefresher = get(),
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
                ratingDrafts = get(),
            )
        }
        single<RatingDraftRepository> { SettingsRatingDraftRepository(settings = get()) }
        factory {
            SummaryViewModel(
                observePollResults = get(),
                observePollState = get(),
                hasUserVoted = get(),
                observeCurrentPotdWinner = get(),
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
                registeredPlayersRefresher = get(),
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
        factory {
            FeedbackScreenViewModel(
                settings = get(),
                submitAppFeedbackUseCase = get(),
            )
        }
        // Onboarding
        factory { AppTourViewModel(settings = get()) }
        single<GuidedTourRepository> { SettingsGuidedTourRepository(settings = get()) }
        factory { GuidedTourViewModel(repository = get()) }
        factory { PrivacyConsentViewModel(settings = get()) }
        factory { SettingsScreenViewModel(settings = get()) }
        // What's New after Update
        factory { NewInTheAppViewModel(settings = get()) }
    }
