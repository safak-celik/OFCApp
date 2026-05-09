package com.example.ofcapp.screens.survey

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.auth.LoginRepository
import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.base.BaseViewModel
import com.example.ofcapp.usecases.EndPollUseCase
import com.example.ofcapp.usecases.HasUserVotedUseCase
import com.example.ofcapp.usecases.IsCurrentUserHostUseCase
import com.example.ofcapp.usecases.ObservePollStateUseCase
import com.example.ofcapp.usecases.SubmitRatingsUseCase
import com.example.ofcapp.user.User
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Clock

class SurveyScreenViewModel(
    private val loginRepository: LoginRepository,
    private val submitRatingsUseCase: SubmitRatingsUseCase,
    private val observePollStateUseCase: ObservePollStateUseCase,
    private val endPollUseCase: EndPollUseCase,
    private val hasUserVotedUseCase: HasUserVotedUseCase,
    private val isCurrentUserHostUseCase: IsCurrentUserHostUseCase,
    initialState: SurveyScreenViewState = SurveyScreenViewState.empty(),
) : BaseViewModel<SurveyScreenViewState, SurveyScreenEvent>(initialState = initialState) {
    private var countdownJob: Job? = null
    private var voteStatusJob: Job? = null
    private var loggedInPlayerName: String? = LoginSessionStore.currentSession?.playerName

    init {
        restoreLoggedInPlayer()
        resolveHostStatus()
        observePollState()
    }

    override fun onEvent(event: SurveyScreenEvent) {
        when (event) {
            is SurveyScreenEvent.OnRatingChanged -> updateRating(event.playerName, event.rating)
            SurveyScreenEvent.SubmitRatings -> submitRatings()
            SurveyScreenEvent.EndPollAsHost -> endPollAsHost()
            SurveyScreenEvent.ConsumeNavigationTarget -> updateState { copy(navigationTarget = null) }
        }
    }

    private fun updateRating(
        playerName: String,
        rating: Int,
    ) {
        if (playerName == loggedInPlayerName) return

        updateState {
            copy(currentRatings = currentRatings + (playerName to rating))
        }
    }

    private fun restoreLoggedInPlayer() {
        viewModelScope.launch {
            loginRepository.restoreSession()
                .onSuccess { session ->
                    loggedInPlayerName = session?.playerName
                    syncUsersForAllowedParticipants(state.allowedParticipantNames, state.isVotingActive)
                }
                .onFailure {
                    loggedInPlayerName = null
                    syncUsersForAllowedParticipants(state.allowedParticipantNames, state.isVotingActive)
                }
        }
    }

    private fun buildSurveyUsers(
        participantNames: List<String>,
        excludedPlayer: String?,
    ): List<User> {
        return participantNames
            .filterNot { it == excludedPlayer }
            .map { playerName ->
                User(
                    hostUser = PlayerDirectory.isHost(playerName),
                    name = playerName,
                    rating = 0,
                )
            }
    }

    private fun syncUsersForAllowedParticipants(
        participantNames: List<String>,
        isVotingActive: Boolean,
    ) {
        val normalizedParticipants =
            participantNames
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()

        val users = buildSurveyUsers(normalizedParticipants, loggedInPlayerName)
        val validNames = users.mapTo(mutableSetOf()) { it.name }
        val isEligible =
            !isVotingActive || (
                loggedInPlayerName != null && loggedInPlayerName in normalizedParticipants
                )

        updateState {
            copy(
                users = users,
                allowedParticipantNames = normalizedParticipants,
                isCurrentUserEligibleForCurrentPoll = isEligible,
                currentRatings = currentRatings.filterKeys { key -> key in validNames },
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
                            isHostStatusResolved = true,
                        )
                    }
                }
                .onFailure {
                    updateState {
                        copy(
                            isCurrentUserHost = false,
                            isHostStatusResolved = true,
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
                        val selectedParticipants = pollSession.selectedParticipants
                        if (pollSession.isActive) {
                            val isNewRound = state.currentPollId != pollSession.pollId
                            val users = buildSurveyUsers(selectedParticipants, loggedInPlayerName)
                            val validNames = users.mapTo(mutableSetOf()) { it.name }
                            val isEligible = loggedInPlayerName != null && loggedInPlayerName in selectedParticipants
                            updateState {
                                copy(
                                    users = users,
                                    allowedParticipantNames = selectedParticipants,
                                    isVotingActive = true,
                                    currentPollId = pollSession.pollId,
                                    hasUserVoted = false,
                                    isVoteStatusResolved = false,
                                    isCurrentUserEligibleForCurrentPoll = isEligible,
                                    currentRatings =
                                    if (isNewRound) {
                                        emptyMap()
                                    } else {
                                        currentRatings.filterKeys { key -> key in validNames }
                                    },
                                )
                            }
                            resolveHasUserVoted()
                            startLocalCountdown(pollSession.endTimeMs)
                        } else {
                            val users = buildSurveyUsers(selectedParticipants, loggedInPlayerName)
                            val validNames = users.mapTo(mutableSetOf()) { it.name }
                            updateState {
                                copy(
                                    users = users,
                                    allowedParticipantNames = selectedParticipants,
                                    isVotingActive = false,
                                    currentPollId = pollSession.pollId,
                                    hasUserVoted = false,
                                    isVoteStatusResolved = true,
                                    isCurrentUserEligibleForCurrentPoll = true,
                                    timeLeftSeconds = 0,
                                    currentRatings = currentRatings.filterKeys { key -> key in validNames },
                                    isSubmitLoading = false,
                                    isEndLoading = false,
                                )
                            }
                            voteStatusJob?.cancel()
                            countdownJob?.cancel()
                        }
                    }
                    .onFailure {
                        updateState {
                            copy(
                                isSubmitLoading = false,
                                isEndLoading = false,
                            )
                        }
                    }
            }
        }
    }

    private fun resolveHasUserVoted() {
        voteStatusJob?.cancel()

        voteStatusJob =
            viewModelScope.launch {
                val result = hasUserVotedUseCase()
                result
                    .onSuccess { hasVoted ->
                        updateState {
                            copy(
                                hasUserVoted = hasVoted,
                                isVoteStatusResolved = true,
                            )
                        }
                    }
                    .onFailure {
                        updateState {
                            copy(
                                hasUserVoted = true,
                                isVoteStatusResolved = true,
                            )
                        }
                    }
            }
    }

    private fun startLocalCountdown(endTimeMs: Long) {
        countdownJob?.cancel()

        countdownJob =
            viewModelScope.launch {
                while (true) {
                    val nowMs = Clock.System.now().toEpochMilliseconds()
                    val remainingMs = endTimeMs - nowMs

                    if (remainingMs > 0) {
                        updateState { copy(timeLeftSeconds = (remainingMs / 1000).toInt()) }
                        delay(1000)
                    } else {
                        updateState {
                            copy(
                                timeLeftSeconds = 0,
                                isSubmitLoading = false,
                            )
                        }

                        if (state.isCurrentUserHost) {
                            endPollAsHost()
                        }
                        break
                    }
                }
            }
    }

    private fun submitRatings() {
        if (!state.isVotingActive || state.timeLeftSeconds <= 0) {
            updateState {
                copy(
                    isSubmitLoading = false,
                )
            }
            return
        }

        if (!state.isVoteStatusResolved) {
            return
        }

        if (state.isVotingActive && state.hasUserVoted) {
            return
        }

        if (state.isVotingActive && !state.isCurrentUserEligibleForCurrentPoll) {
            return
        }

        updateState {
            copy(
                isSubmitLoading = true,
            )
        }

        viewModelScope.launch {
            val ratingsWithoutSelf =
                state.currentRatings
                    .filterKeys { ratedPlayer -> ratedPlayer != loggedInPlayerName }

            if (ratingsWithoutSelf.isEmpty()) {
                updateState {
                    copy(
                        isSubmitLoading = false,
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
                            navigationTarget = SurveyNavigationTarget.SUMMARY_SCREEN,
                        )
                    }
                }
                .onFailure {
                    updateState {
                        copy(
                            isSubmitLoading = false,
                        )
                    }
                }
        }
    }

    private fun endPollAsHost() {
        if (!state.isCurrentUserHost) {
            return
        }

        updateState {
            copy(
                isEndLoading = true,
            )
        }

        viewModelScope.launch {
            val result = endPollUseCase()
            result
                .onSuccess {
                    updateState {
                        copy(
                            isEndLoading = false,
                            navigationTarget = SurveyNavigationTarget.SUMMARY_SCREEN,
                        )
                    }
                }
                .onFailure {
                    updateState {
                        copy(
                            isEndLoading = false,
                        )
                    }
                }
        }
    }
}
