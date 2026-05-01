package com.example.ofcapp.screens.home

import com.example.ofcapp.base.BaseViewState

data class HomeScreenViewState(
    val isSurveyAvailable: Boolean
) : BaseViewState {
    companion object {
        fun empty(): HomeScreenViewState {
            return HomeScreenViewState(
                isSurveyAvailable = true
            )
        }
    }
}

