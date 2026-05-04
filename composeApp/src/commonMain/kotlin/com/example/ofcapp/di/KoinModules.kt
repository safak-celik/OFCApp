package com.example.ofcapp.di

import com.example.ofcapp.auth.FirebaseLoginRepository
import com.example.ofcapp.auth.LoginRepository
import com.example.ofcapp.config.AppConfigService
import com.example.ofcapp.config.AppConfigViewModel
import com.example.ofcapp.config.FirebaseAppConfigService
import com.example.ofcapp.firebase.EndPollUseCase
import com.example.ofcapp.firebase.EndPotdAsHostUseCase
import com.example.ofcapp.firebase.FirestorePotdRepository
import com.example.ofcapp.firebase.FirestorePollRepository
import com.example.ofcapp.firebase.HasUserVotedUseCase
import com.example.ofcapp.firebase.HasUserVotedPotdUseCase
import com.example.ofcapp.firebase.IsCurrentUserHostUseCase
import com.example.ofcapp.firebase.IsCurrentUserHostPotdUseCase
import com.example.ofcapp.firebase.LoadCurrentPotdWinnerUseCase
import com.example.ofcapp.firebase.LoadCurrentPollSummaryUseCase
import com.example.ofcapp.firebase.LoadPlayerPotdTitlesCountUseCase
import com.example.ofcapp.firebase.LoadPlayerRatingsUseCase
import com.example.ofcapp.firebase.ObservePotdStateUseCase
import com.example.ofcapp.firebase.ObservePollStateUseCase
import com.example.ofcapp.firebase.PotdRepository
import com.example.ofcapp.firebase.PotdViewModel
import com.example.ofcapp.firebase.PollRepository
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.firebase.ResetAllRatingsAsHostUseCase
import com.example.ofcapp.firebase.StartPotdAsHostUseCase
import com.example.ofcapp.firebase.StartPollAsHostUseCase
import com.example.ofcapp.firebase.SubmitPotdVoteUseCase
import com.example.ofcapp.firebase.SubmitRatingsUseCase
import com.example.ofcapp.screens.clubstats.EaOtisProClubStatsRepository
import com.example.ofcapp.screens.clubstats.OtisProClubStatsRepository
import com.example.ofcapp.screens.clubstats.ClubStatsViewModel
import com.example.ofcapp.screens.clubstats.details.PlayerDetailViewModel
import com.example.ofcapp.screens.summary.details.PlayerRatingsDetailViewModel
import com.example.ofcapp.screens.login.LoginViewModel
import com.example.ofcapp.screens.summary.SummaryViewModel
import com.example.ofcapp.screens.survey.SurveyScreenViewModel
import org.koin.core.module.Module
import org.koin.dsl.module

val appModule: Module = module {
    // Repositories
    single<LoginRepository> { FirebaseLoginRepository() }
    single<AppConfigService> { FirebaseAppConfigService() }
    single<PollRepository> { FirestorePollRepository() }
    single<PotdRepository> { FirestorePotdRepository() }
    single<OtisProClubStatsRepository> { EaOtisProClubStatsRepository() }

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

    // POTD UseCases
    factory { StartPotdAsHostUseCase(get()) }
    factory { SubmitPotdVoteUseCase(get()) }
    factory { ObservePotdStateUseCase(get()) }
    factory { EndPotdAsHostUseCase(get()) }
    factory { HasUserVotedPotdUseCase(get()) }
    factory { IsCurrentUserHostPotdUseCase(get()) }
    factory { LoadCurrentPotdWinnerUseCase(get()) }
    factory { LoadPlayerPotdTitlesCountUseCase(get()) }

    // ViewModels
    factory {
        AppConfigViewModel(
            appConfigService = get()
        )
    }
    factory {
        LoginViewModel(
            loginRepository = get()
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
            isCurrentUserHostUseCase = get()
        )
    }
    factory {
        SurveyScreenViewModel(
            loginRepository = get(),
            submitRatingsUseCase = get(),
            observePollStateUseCase = get(),
            endPollUseCase = get(),
            hasUserVotedUseCase = get(),
            isCurrentUserHostUseCase = get()
        )
    }
    factory {
        SummaryViewModel(
            loadCurrentPollSummaryUseCase = get(),
            loadCurrentPotdWinnerUseCase = get()
        )
    }
    factory { params ->
        PlayerRatingsDetailViewModel(
            playerName = params.get(),
            loadPlayerRatingsUseCase = get(),
            loadPlayerPotdTitlesCountUseCase = get()
        )
    }
    factory {
        PotdViewModel(
            startPotdAsHostUseCase = get(),
            submitPotdVoteUseCase = get(),
            observePotdStateUseCase = get(),
            endPotdAsHostUseCase = get(),
            hasUserVotedPotdUseCase = get(),
            isCurrentUserHostPotdUseCase = get()
        )
    }
    factory {
        ClubStatsViewModel(
            repository = get()
        )
    }
    factory { params ->
        PlayerDetailViewModel(
            playerName = params.get(),
            repository = get()
        )
    }
}


