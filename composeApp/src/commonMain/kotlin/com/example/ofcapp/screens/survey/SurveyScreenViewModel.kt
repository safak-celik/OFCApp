package com.example.ofcapp.screens.survey

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.User.User
import com.example.ofcapp.auth.FirebaseLoginRepository
import com.example.ofcapp.auth.LoginRepository
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.firebase.EndPollUseCase
import com.example.ofcapp.firebase.FirestorePollRepository
import com.example.ofcapp.firebase.HasUserVotedUseCase
import com.example.ofcapp.firebase.IsCurrentUserHostUseCase
import com.example.ofcapp.firebase.ObservePollStateUseCase
import com.example.ofcapp.firebase.PollRepository
import com.example.ofcapp.firebase.SubmitRatingsUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Clock

class SurveyScreenViewModel(
    private val repository: PollRepository = FirestorePollRepository(),
    private val loginRepository: LoginRepository = FirebaseLoginRepository(),
    private val submitRatingsUseCase: SubmitRatingsUseCase = SubmitRatingsUseCase(repository),
    private val observePollStateUseCase: ObservePollStateUseCase = ObservePollStateUseCase(repository),
    private val endPollUseCase: EndPollUseCase = EndPollUseCase(repository),
    private val hasUserVotedUseCase: HasUserVotedUseCase = HasUserVotedUseCase(repository),
    private val isCurrentUserHostUseCase: IsCurrentUserHostUseCase = IsCurrentUserHostUseCase(repository),
    initialState: SurveyScreenViewState = SurveyScreenViewState.empty()
) : BaseViewModel<SurveyScreenViewState, SurveyScreenEvent>(initialState = initialState) {

    private var countdownJob: Job? = null
    private var voteStatusJob: Job? = null
    private var loggedInPlayerName: String? = null

    init {
        loadSurveyUsers()
        resolveHostStatus()
        observePollState()
    }

    override fun onEvent(event: SurveyScreenEvent) {
        when (event) {
            is SurveyScreenEvent.OnRatingChanged -> updateRating(event.playerName, event.rating)
            SurveyScreenEvent.SubmitRatings -> submitRatings()
            SurveyScreenEvent.EndPollAsHost -> endPollAsHost()
            SurveyScreenEvent.ConsumeSnackbarMessage -> updateState { copy(snackbarMessage = null) }
            SurveyScreenEvent.ConsumeNavigationTarget -> updateState { copy(navigationTarget = null) }
        }
    }

    private fun updateRating(playerName: String, rating: Int) {
        if (playerName == loggedInPlayerName) return

        updateState {
            copy(currentRatings = currentRatings + (playerName to rating))
        }
    }

    private fun loadSurveyUsers() {
        viewModelScope.launch {
            loginRepository.restoreSession()
                .onSuccess { session ->
                    loggedInPlayerName = session?.playerName
                    val users = buildSurveyUsers(loggedInPlayerName)
                    val validNames = users.mapTo(mutableSetOf()) { it.name }

                    updateState {
                        copy(
                            users = users,
                            currentRatings = currentRatings.filterKeys { key -> key in validNames }
                        )
                    }
                }
                .onFailure {
                    val users = buildSurveyUsers(excludedPlayer = null)
                    updateState { copy(users = users) }
                }
        }
    }

    private fun buildSurveyUsers(excludedPlayer: String?): List<User> {
        return PlayerDirectory.players
            .filterNot { it == excludedPlayer }
            .map { playerName ->
                User(
                    hostUser = PlayerDirectory.isHost(playerName),
                    name = playerName,
                    rating = 0
                )
            }
    }

    private fun resolveHostStatus() {
        viewModelScope.launch {
            val result = isCurrentUserHostUseCase()
            result
                .onSuccess { isHost ->
                    updateState {
                        copy(
                            isCurrentUserHost = isHost,
                            isHostStatusResolved = true
                        )
                    }
                }
                .onFailure {
                    updateState {
                        copy(
                            isCurrentUserHost = false,
                            isHostStatusResolved = true
                        )
                    }
                }
        }
    }

    private fun observePollState() {
        viewModelScope.launch {
            observePollStateUseCase().collect { result ->
                result
                    .onSuccess { pollSession ->
                        if (pollSession.isActive) {
                            val isNewRound = state.currentPollId != pollSession.pollId
                            updateState {
                                copy(
                                    isVotingActive = true,
                                    currentPollId = pollSession.pollId,
                                    hasUserVoted = false,
                                    isVoteStatusResolved = false,
                                    currentRatings = if (isNewRound) emptyMap() else currentRatings,
                                    snackbarMessage = null
                                )
                            }
                            resolveHasUserVoted()
                            startLocalCountdown(pollSession.endTimeMs)
                        } else {
                            updateState {
                                copy(
                                    isVotingActive = false,
                                    currentPollId = pollSession.pollId,
                                    hasUserVoted = false,
                                    isVoteStatusResolved = true,
                                    timeLeftSeconds = 0,
                                    isSubmitLoading = false,
                                    isEndLoading = false
                                )
                            }
                            voteStatusJob?.cancel()
                            countdownJob?.cancel()
                        }
                    }
                    .onFailure { throwable ->
                        updateState {
                            copy(
                                isSubmitLoading = false,
                                isEndLoading = false,
                                snackbarMessage = throwable.message ?: "Unbekannter Fehler"
                            )
                        }
                    }
            }
        }
    }

    private fun resolveHasUserVoted() {
        voteStatusJob?.cancel()

        voteStatusJob = viewModelScope.launch {
            val result = hasUserVotedUseCase()
            result
                .onSuccess { hasVoted ->
                    updateState {
                        copy(
                            hasUserVoted = hasVoted,
                            isVoteStatusResolved = true,
                            navigationTarget = if (
                                isVotingActive &&
                                hasVoted &&
                                !isCurrentUserHost &&
                                navigationTarget == null
                            ) SurveyNavigationTarget.POLL_SCREEN else navigationTarget
                        )
                    }
                }
                .onFailure {
                    updateState {
                        copy(
                            hasUserVoted = true,
                            isVoteStatusResolved = true,
                            snackbarMessage = "Vote-Status konnte nicht geladen werden."
                        )
                    }
                }
        }
    }

    private fun startLocalCountdown(endTimeMs: Long) {
        countdownJob?.cancel()

        countdownJob = viewModelScope.launch {
            while (true) {
                val nowMs = Clock.System.now().toEpochMilliseconds()
                val remainingMs = endTimeMs - nowMs

                if (remainingMs > 0) {
                    updateState { copy(timeLeftSeconds = (remainingMs / 1000).toInt()) }
                    delay(1000)
                } else {
                    updateState { copy(timeLeftSeconds = 0) }

                    if (state.isCurrentUserHost) {
                        endPollAsHost(autoTriggered = true)
                    }
                    break
                }
            }
        }
    }

    private fun submitRatings() {
        if (!state.isVoteStatusResolved) {
            updateState {
                copy(snackbarMessage = "Vote-Status wird noch geladen. Bitte kurz warten.")
            }
            return
        }

        if (state.isVotingActive && state.hasUserVoted) {
            updateState {
                copy(snackbarMessage = "Du hast bereits abgestimmt. Bitte warte bis der Timer abgelaufen ist.")
            }
            return
        }

        updateState {
            copy(
                isSubmitLoading = true,
                snackbarMessage = null
            )
        }

        viewModelScope.launch {
            val ratingsWithoutSelf = state.currentRatings
                .filterKeys { ratedPlayer -> ratedPlayer != loggedInPlayerName }

            if (ratingsWithoutSelf.isEmpty()) {
                updateState {
                    copy(
                        isSubmitLoading = false,
                        snackbarMessage = "Bitte bewerte mindestens einen anderen Spieler."
                    )
                }
                return@launch
            }

            val result = submitRatingsUseCase(ratingsWithoutSelf)
            result
                .onSuccess {
                    updateState {
                        copy(
                            hasUserVoted = true,
                            isVoteStatusResolved = true,
                            isSubmitLoading = false,
                            snackbarMessage = "Bewertungen gespeichert",
                            navigationTarget = SurveyNavigationTarget.SUMMARY_SCREEN
                        )
                    }
                }
                .onFailure { throwable ->
                    updateState {
                        copy(
                            isSubmitLoading = false,
                            snackbarMessage = throwable.message ?: "Bewertungen konnten nicht gespeichert werden."
                        )
                    }
                }
        }
    }

    private fun endPollAsHost(autoTriggered: Boolean = false) {
        if (!state.isCurrentUserHost) {
            updateState {
                copy(snackbarMessage = "Nur der Host darf die Umfrage beenden.")
            }
            return
        }

        updateState {
            copy(
                isEndLoading = true,
                snackbarMessage = null
            )
        }

        viewModelScope.launch {
            val result = endPollUseCase()
            result
                .onSuccess {
                    updateState {
                        copy(
                            isEndLoading = false,
                            snackbarMessage = if (autoTriggered) null else "Umfrage beendet",
                            navigationTarget = SurveyNavigationTarget.SUMMARY_SCREEN
                        )
                    }
                }
                .onFailure { throwable ->
                    updateState {
                        copy(
                            isEndLoading = false,
                            snackbarMessage = throwable.message ?: "Umfrage konnte nicht beendet werden."
                        )
                    }
                }
        }
    }
}

