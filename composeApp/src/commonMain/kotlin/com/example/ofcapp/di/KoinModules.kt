package com.example.ofcapp.di

import com.example.ofcapp.auth.FirebaseLoginRepository
import com.example.ofcapp.auth.LoginRepository
import com.example.ofcapp.firebase.EndPollUseCase
import com.example.ofcapp.firebase.FirestorePollRepository
import com.example.ofcapp.firebase.HasUserVotedUseCase
import com.example.ofcapp.firebase.IsCurrentUserHostUseCase
import com.example.ofcapp.firebase.LoadCurrentPollSummaryUseCase
import com.example.ofcapp.firebase.LoadPlayerRatingsUseCase
import com.example.ofcapp.firebase.ObservePollStateUseCase
import com.example.ofcapp.firebase.PollRepository
import com.example.ofcapp.firebase.PollViewModel
import com.example.ofcapp.firebase.ResetAllRatingsAsHostUseCase
import com.example.ofcapp.firebase.StartPollAsHostUseCase
import com.example.ofcapp.firebase.SubmitRatingsUseCase
import com.example.ofcapp.screens.clubstats.EaOtisProClubStatsRepository
import com.example.ofcapp.screens.clubstats.OtisProClubStatsRepository
import com.example.ofcapp.screens.clubstats.OtisProClubStatsViewModel
import com.example.ofcapp.screens.clubstats.details.OtisProClubPlayerDetailViewModel
import com.example.ofcapp.screens.details.PlayerRatingsDetailViewModel
import com.example.ofcapp.screens.login.LoginViewModel
import com.example.ofcapp.screens.summary.SummaryViewModel
import com.example.ofcapp.screens.survey.SurveyScreenViewModel
import org.koin.core.module.Module
import org.koin.dsl.module

val appModule: Module = module {
    // Repositories
    single<LoginRepository> { FirebaseLoginRepository() }
    single<PollRepository> { FirestorePollRepository() }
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

    // ViewModels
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
            loadCurrentPollSummaryUseCase = get()
        )
    }
    factory { params ->
        PlayerRatingsDetailViewModel(
            playerName = params.get(),
            loadPlayerRatingsUseCase = get()
        )
    }
    factory {
        OtisProClubStatsViewModel(
            repository = get()
        )
    }
    factory { params ->
        OtisProClubPlayerDetailViewModel(
            playerName = params.get(),
            repository = get()
        )
    }
}


