package com.example.ofcapp.screens.survey

import com.example.ofcapp.User.User
import com.example.ofcapp.base.BaseViewState

enum class SurveyNavigationTarget {
    POLL_SCREEN,
    SUMMARY_SCREEN
}

data class SurveyScreenViewState(
    val users: List<User>,
    val currentRatings: Map<String, Int>,
    val currentPollId: String?,
    val isVotingActive: Boolean,
    val timeLeftSeconds: Int,
    val hasUserVoted: Boolean,
    val isVoteStatusResolved: Boolean,
    val isCurrentUserHost: Boolean,
    val isHostStatusResolved: Boolean,
    val isSubmitLoading: Boolean,
    val isEndLoading: Boolean,
    val snackbarMessage: String?,
    val navigationTarget: SurveyNavigationTarget?
) : BaseViewState {
    val canSubmit: Boolean
        get() = !isSubmitLoading && !hasUserVoted

    val shouldShowThankYouState: Boolean
        get() = !isVotingActive || (isVotingActive && hasUserVoted)

    companion object {
        fun empty(users: List<User> = defaultSurveyUsers()): SurveyScreenViewState {
            return SurveyScreenViewState(
                users = users,
                currentRatings = emptyMap(),
                currentPollId = null,
                isVotingActive = false,
                timeLeftSeconds = 0,
                hasUserVoted = false,
                isVoteStatusResolved = false,
                isCurrentUserHost = false,
                isHostStatusResolved = false,
                isSubmitLoading = false,
                isEndLoading = false,
                snackbarMessage = null,
                navigationTarget = null
            )
        }

        private fun defaultSurveyUsers(): List<User> {
            return listOf(
                User(hostUser = true, name = "Yavsaki", rating = 0),
                User(hostUser = false, name = "Otis", rating = 0),
                User(hostUser = false, name = "King", rating = 0),
                User(hostUser = false, name = "Ameise", rating = 0),
                User(hostUser = false, name = "Randy", rating = 0),
                User(hostUser = false, name = "Espresso", rating = 0),
                User(hostUser = false, name = "Aybogen", rating = 0),
                User(hostUser = false, name = "KKK", rating = 0),
                User(hostUser = false, name = "Agent", rating = 0)
            )
        }
    }
}

