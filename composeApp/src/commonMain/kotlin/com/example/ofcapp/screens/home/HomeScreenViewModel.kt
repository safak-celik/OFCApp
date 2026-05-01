package com.example.ofcapp.screens.home

import com.example.ofcapp.base.BaseViewModel

class HomeScreenViewModel(
    initialState: HomeScreenViewState = HomeScreenViewState.empty(),
): BaseViewModel<HomeScreenViewState, HomeScreenEvent>(initialState = initialState) {


    override fun onEvent(event: HomeScreenEvent) {
        when(event) {
            is HomeScreenEvent.OnStartSurveyClick -> {
                updateState {
                    copy(isSurveyAvailable = event.surveyIsAvailable)
                }
            }
        }
    }
}