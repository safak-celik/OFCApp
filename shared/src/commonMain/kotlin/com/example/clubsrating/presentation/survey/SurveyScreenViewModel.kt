package com.example.clubsrating.presentation.survey

import androidx.lifecycle.viewModelScope
import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.PollAnalyticsEvent
import com.example.clubsrating.auth.PlayerDirectory
import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.toAppError
import com.example.clubsrating.domain.model.user.User
import com.example.clubsrating.domain.usecase.login.RestoreSessionUseCase
import com.example.clubsrating.feature.poll.domain.model.VotingEndOption
import com.example.clubsrating.feature.poll.domain.model.isVotingSessionActive
import com.example.clubsrating.feature.poll.domain.policy.VoteStatusPolicy
import com.example.clubsrating.feature.poll.domain.repository.RatingDraftKey
import com.example.clubsrating.feature.poll.domain.repository.RatingDraftRepository
import com.example.clubsrating.feature.poll.domain.usecase.poll.EndPollUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.HasUserVotedUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.IsCurrentUserHostUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.ObservePollStateUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.SubmitRatingsUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

class SurveyScreenViewModel(
    private val restoreSessionUseCase: RestoreSessionUseCase,
    private val submitRatingsUseCase: SubmitRatingsUseCase,
    private val observePollStateUseCase: ObservePollStateUseCase,
    private val endPollUseCase: EndPollUseCase,
    private val hasUserVotedUseCase: HasUserVotedUseCase,
    private val isCurrentUserHostUseCase: IsCurrentUserHostUseCase,
    private val ratingDrafts: RatingDraftRepository = RatingDraftRepository.None,
    initialState: SurveyScreenViewState = SurveyScreenViewState.empty(),
) : BaseViewModel<SurveyScreenViewState, SurveyScreenEvent>(initialState = initialState) {
    private var countdownJob: Job? = null
    private var voteStatusJob: Job? = null
    private var loggedInPlayerName: String? = null
    private var loggedInTeamId: String? = null

    /** The ballot the ratings on screen belong to; its draft has been restored. */
    private var draftKey: RatingDraftKey? = null
    private var isPlayerResolved = false
    private var isPollResolved = false

    init {
        restoreLoggedInPlayer()
        resolveHostStatus()
        observePollState()
    }

    override fun onEvent(event: SurveyScreenEvent) {
        when (event) {
            is SurveyScreenEvent.OnRatingChanged -> updateRating(event.playerName, event.rating)
            SurveyScreenEvent.SubmitRatings -> {
                AnalyticsManager.logEvent(PollAnalyticsEvent.SURVEY_SUBMIT_CLICKED)
                submitRatings()
            }
            SurveyScreenEvent.EndPollAsHost -> endPollAsHost()
            SurveyScreenEvent.ConsumeNavigationTarget -> updateState { copy(navigationTarget = null) }
            SurveyScreenEvent.DismissSubmitError -> updateState { copy(submitFailure = null) }
            SurveyScreenEvent.DismissEndError -> updateState { copy(endFailure = null) }
        }
    }

    private fun updateRating(
        playerName: String,
        rating: Int,
    ) {
        if (playerName == loggedInPlayerName) return

        updateState {
            copy(currentRatings = currentRatings + (playerName to rating), submitFailure = null)
        }
        draftKey?.let { ratingDrafts.save(it, state.currentRatings) }
    }

    /** Puts back what the player had already rated, once it is known who they are and which poll is running. */
    private fun restoreDraft() {
        if (!state.isVotingActive) return
        val playerName = loggedInPlayerName ?: return
        val teamId = loggedInTeamId ?: return
        val pollId = state.currentPollId?.takeIf { it.isNotBlank() } ?: return
        val key = RatingDraftKey(teamId = teamId, pollId = pollId, playerName = playerName)
        if (key == draftKey) return
        draftKey = key
        val validNames = state.users.mapTo(mutableSetOf()) { it.name }
        val draft = ratingDrafts.load(key).filterKeys { it in validNames }
        // Anything rated while the session was still loading is newer than the draft.
        updateState { copy(currentRatings = draft + currentRatings) }
    }

    private fun restoreLoggedInPlayer() {
        viewModelScope.launch {
            restoreSessionUseCase()
                .onSuccess { session ->
                    loggedInPlayerName = session?.playerName
                    loggedInTeamId = session?.clubKey
                    isPlayerResolved = true
                    syncUsersForAllowedParticipants(state.allowedParticipantNames, state.isVotingActive)
                    restoreDraft()
                }
                .onFailure {
                    loggedInPlayerName = null
                    isPlayerResolved = true
                    syncUsersForAllowedParticipants(state.allowedParticipantNames, state.isVotingActive)
                }
        }
    }

    private fun buildSurveyUsers(
        participantNames: List<String>,
        excludedPlayer: String?,
    ): List<User> = participantNames
        .filterNot { it == excludedPlayer }
        .map { playerName ->
            User(
                hostUser = PlayerDirectory.isHost(playerName),
                name = playerName,
                rating = 0,
            )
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
            !isVotingActive ||
                (
                    loggedInPlayerName != null && loggedInPlayerName in normalizedParticipants
                    )

        updateState {
            copy(
                users = users,
                allowedParticipantNames = normalizedParticipants,
                isCurrentUserEligibleForCurrentPoll = isEligible,
                isEligibilityResolved = isPlayerResolved && isPollResolved,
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
                        isPollResolved = true
                        val selectedParticipants = pollSession.selectedParticipants
                        if (isVotingSessionActive(pollSession.isActive, pollSession.endTimeMs, Clock.System.now().toEpochMilliseconds())) {
                            val isNewRound = state.currentPollId != pollSession.pollId
                            val users = buildSurveyUsers(selectedParticipants, loggedInPlayerName)
                            val validNames = users.mapTo(mutableSetOf()) { it.name }
                            val isEligible = loggedInPlayerName != null && loggedInPlayerName in selectedParticipants
                            updateState {
                                copy(
                                    users = users,
                                    allowedParticipantNames = selectedParticipants,
                                    isVotingActive = true,
                                    timeLimitSeconds = if (pollSession.endTimeMs > 0) {
                                        (VotingEndOption.AFTER_FIVE_MINUTES.durationMs / 1000).toInt()
                                    } else {
                                        0
                                    },
                                    currentPollId = pollSession.pollId,
                                    hasUserVoted = false,
                                    isVoteStatusResolved = false,
                                    submitFailure = submitFailure.takeUnless { isNewRound },
                                    isCurrentUserEligibleForCurrentPoll = isEligible,
                                    isEligibilityResolved = isPlayerResolved,
                                    currentRatings =
                                    if (isNewRound) {
                                        emptyMap()
                                    } else {
                                        currentRatings.filterKeys { key -> key in validNames }
                                    },
                                )
                            }
                            restoreDraft()
                            resolveHasUserVoted()
                            if (pollSession.endTimeMs > 0) {
                                startLocalCountdown(pollSession.endTimeMs)
                            } else {
                                countdownJob?.cancel()
                                updateState { copy(timeLeftSeconds = 0) }
                            }
                        } else {
                            val users = buildSurveyUsers(selectedParticipants, loggedInPlayerName)
                            val validNames = users.mapTo(mutableSetOf()) { it.name }
                            updateState {
                                copy(
                                    users = users,
                                    allowedParticipantNames = selectedParticipants,
                                    isVotingActive = false,
                                    timeLimitSeconds = 0,
                                    currentPollId = pollSession.pollId,
                                    hasUserVoted = false,
                                    isVoteStatusResolved = true,
                                    isCurrentUserEligibleForCurrentPoll = true,
                                    isEligibilityResolved = isPlayerResolved,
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
                val hasVoted = VoteStatusPolicy.awaitAnswer { hasUserVotedUseCase() }
                updateState {
                    copy(
                        hasUserVoted = hasVoted,
                        isVoteStatusResolved = true,
                    )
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
                        delay(1000.milliseconds)
                    } else {
                        updateState {
                            copy(
                                timeLeftSeconds = 0,
                                isVotingActive = false,
                                isSubmitLoading = false,
                            )
                        }
                        break
                    }
                }
            }
    }

    private var failureCount = 0

    private fun submitRatings() {
        if (!state.isEligibilityResolved) return
        if (!state.isVotingActive) {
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
                submitFailure = null,
            )
        }

        launchAction {
            val ratingsWithoutSelf =
                state.currentRatings
                    .filterKeys { ratedPlayer -> ratedPlayer != loggedInPlayerName }

            if (ratingsWithoutSelf.isEmpty()) {
                updateState {
                    copy(
                        isSubmitLoading = false,
                    )
                }
                return@launchAction
            }

            // A ballot can have arrived although its response was lost, and it cannot be sent a second time.
            val result = submitRatingsUseCase(ratingsWithoutSelf)
            // A queued ballot is already visible in the local cache, but it has not arrived.
            val isQueued = result.exceptionOrNull()?.toAppError() == AppError.SEND_PENDING
            val wasStored = result.isSuccess || (!isQueued && hasUserVotedUseCase().getOrDefault(false))
            if (wasStored) ratingDrafts.clear()
            updateState {
                if (wasStored) {
                    copy(
                        hasUserVoted = true,
                        isVoteStatusResolved = true,
                        isSubmitLoading = false,
                        navigationTarget = SurveyNavigationTarget.SUMMARY_SCREEN,
                    )
                } else {
                    copy(
                        isSubmitLoading = false,
                        submitFailure = ActionFailure(result.exceptionOrNull()?.toAppError() ?: AppError.UNKNOWN, ++failureCount),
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

        launchAction {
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
                .onFailure { error ->
                    updateState {
                        copy(
                            isEndLoading = false,
                            endFailure = ActionFailure(error.toAppError(), ++failureCount),
                        )
                    }
                }
        }
    }
}
