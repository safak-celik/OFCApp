package com.example.clubsrating.feature.poll.presentation.playeroftheday

import androidx.lifecycle.viewModelScope
import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.PotdAnalyticsEvent
import com.example.clubsrating.auth.PlayerDirectory
import com.example.clubsrating.base.BaseViewModel
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.core.error.AppError
import com.example.clubsrating.core.error.AppFailureException
import com.example.clubsrating.core.error.toAppError
import com.example.clubsrating.domain.usecase.login.RestoreSessionUseCase
import com.example.clubsrating.feature.poll.domain.model.VotingEndOption
import com.example.clubsrating.feature.poll.domain.model.isVotingSessionActive
import com.example.clubsrating.feature.poll.domain.policy.VoteStatusPolicy
import com.example.clubsrating.feature.poll.domain.repository.RegisteredPlayersRefresher
import com.example.clubsrating.feature.poll.domain.usecase.potd.EndPotdAsHostUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.HasUserVotedPotdUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.IsCurrentUserHostPotdUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.ObservePotdStateUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.StartPotdAsHostUseCase
import com.example.clubsrating.feature.poll.domain.usecase.potd.SubmitPotdVoteUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

class PotdViewModel(
    private val restoreSessionUseCase: RestoreSessionUseCase,
    private val startPotdAsHostUseCase: StartPotdAsHostUseCase,
    private val submitPotdVoteUseCase: SubmitPotdVoteUseCase,
    private val observePotdStateUseCase: ObservePotdStateUseCase,
    private val endPotdAsHostUseCase: EndPotdAsHostUseCase,
    private val hasUserVotedPotdUseCase: HasUserVotedPotdUseCase,
    private val isCurrentUserHostPotdUseCase: IsCurrentUserHostPotdUseCase,
    private val registeredPlayersRefresher: RegisteredPlayersRefresher = RegisteredPlayersRefresher {},
) : BaseViewModel<PotdViewState, PotdEvent>(
    initialState = PotdViewState(),
) {
    private var sessionExpiryJob: Job? = null
    private var voteStatusJob: Job? = null
    private var participantsObserverJob: Job? = null

    init {
        observeAvailableParticipants()
        resolveHostStatus()
        observeRegisteredPlayers()
        observePotdState()
    }

    private fun observeAvailableParticipants() {
        participantsObserverJob?.cancel()
        participantsObserverJob =
            viewModelScope.launch {
                PlayerDirectory.observeCurrentClubPlayers().collect { players ->
                    updateState {
                        val normalizedAvailable = players.distinct()
                        val shouldPruneSelection = !isVotingActive
                        val normalizedSelected =
                            if (shouldPruneSelection) {
                                selectedParticipants
                                    .filter { it in normalizedAvailable }
                                    .distinct()
                            } else {
                                selectedParticipants
                            }

                        val hadNoParticipantsBefore = availableParticipants.isEmpty()
                        val nextSelectedParticipants =
                            if (!isVotingActive && hadNoParticipantsBefore && normalizedSelected.isEmpty() && normalizedAvailable.isNotEmpty()) {
                                normalizedAvailable
                            } else {
                                normalizedSelected
                            }

                        val nextCandidates = nextSelectedParticipants.filterNot { it == currentPlayerName }

                        copy(
                            availableParticipants = normalizedAvailable,
                            selectedParticipants = nextSelectedParticipants,
                            voteCandidates = nextCandidates,
                            selectedCandidate = selectedCandidate?.takeIf { it in nextCandidates },
                        )
                    }
                }
            }
    }

    override fun onEvent(event: PotdEvent) {
        when (event) {
            PotdEvent.StartPotdAsHost -> startPotdAsHost()
            PotdEvent.EndPotdAsHost -> endPotdAsHost()
            is PotdEvent.ToggleParticipantSelection -> toggleParticipantSelection(event.playerName)
            PotdEvent.SelectAllParticipants -> selectAllParticipants()
            PotdEvent.ClearParticipantSelection -> clearParticipantSelection()
            is PotdEvent.SelectEndOption -> {
                if (state.canEditParticipants) updateState { copy(endOption = event.option) }
            }
            PotdEvent.ResetEndOption -> updateState { copy(endOption = VotingEndOption.AFTER_FIVE_MINUTES) }
            is PotdEvent.SelectCandidate -> selectCandidate(event.playerName)
            PotdEvent.SubmitVote -> {
                AnalyticsManager.logEvent(PotdAnalyticsEvent.VOTE_SUBMIT_CLICKED)
                submitVote()
            }
            PotdEvent.RefreshRegisteredPlayers -> refreshRegisteredPlayers()
            PotdEvent.ConsumeActionState -> consumeActionState()
            PotdEvent.DismissActionError -> updateState { copy(failedAction = null) }
        }
    }

    private fun toggleParticipantSelection(playerName: String) {
        if (!state.canEditParticipants) return

        val normalizedName = playerName.trim()
        if (normalizedName.isEmpty() || normalizedName !in state.availableParticipants) return

        updateState {
            val updatedParticipants =
                if (normalizedName in selectedParticipants) {
                    selectedParticipants - normalizedName
                } else {
                    (selectedParticipants + normalizedName)
                        .distinct()
                        .sortedBy { participant -> availableParticipants.indexOf(participant) }
                }
            copy(selectedParticipants = updatedParticipants)
        }
    }

    private fun selectAllParticipants() {
        if (!state.canEditParticipants) return
        updateState { copy(selectedParticipants = availableParticipants) }
    }

    private fun clearParticipantSelection() {
        if (!state.canEditParticipants) return
        updateState { copy(selectedParticipants = emptyList()) }
    }

    private fun selectCandidate(playerName: String) {
        if (!state.isVotingActive || !state.isCurrentUserSelectedParticipant || state.hasUserVoted) return
        if (playerName !in state.voteCandidates) return
        updateState { copy(selectedCandidate = playerName) }
    }

    private fun resolveHostStatus() {
        viewModelScope.launch {
            val sessionResult = restoreSessionUseCase()
            val hostResult = isCurrentUserHostPotdUseCase()
            val session = sessionResult.getOrNull()
            hostResult
                .onSuccess { isHost ->
                    updateState {
                        withPlayerName(session?.playerName.orEmpty()).copy(
                            isCurrentUserHost = isHost,
                            isHostStatusResolved = true,
                        )
                    }
                }
                .onFailure {
                    updateState {
                        withPlayerName(session?.playerName.orEmpty()).copy(
                            isCurrentUserHost = false,
                            isHostStatusResolved = true,
                        )
                    }
                }
        }
    }

    /** The round may have arrived before the name was known, so the candidates are filtered again. */
    private fun PotdViewState.withPlayerName(playerName: String): PotdViewState {
        val candidates = selectedParticipants.filterNot { it == playerName }
        return copy(
            currentPlayerName = playerName,
            voteCandidates = candidates,
            selectedCandidate = selectedCandidate?.takeIf { it in candidates },
        )
    }

    private fun observeRegisteredPlayers() {
        viewModelScope.launch {
            PlayerDirectory.observeCurrentClubRegisteredPlayers().collect { players ->
                updateState { copy(registeredPlayers = players) }
            }
        }
    }

    private var registeredPlayersJob: Job? = null

    // Someone may have joined since the team was opened.
    private fun refreshRegisteredPlayers() {
        if (registeredPlayersJob?.isActive == true) return
        registeredPlayersJob = viewModelScope.launch { registeredPlayersRefresher.refresh() }
    }

    private fun consumeActionState() {
        updateState {
            copy(
                actionState = PotdActionState.Idle,
            )
        }
    }

    private fun startPotdAsHost() {
        launchAction {
            if (!state.isHostStatusResolved) {
                updateFailureState(PotdAction.START_POTD, IllegalStateException("Host-Status wird noch geladen."), showInErrorSheet = false)
                return@launchAction
            }

            if (!state.isCurrentUserHost) {
                updateFailureState(PotdAction.START_POTD, AppFailureException(AppError.NO_PERMISSION, "Nur der Host darf starten."))
                return@launchAction
            }

            if (state.selectedParticipants.size < 2) {
                updateFailureState(
                    PotdAction.START_POTD,
                    IllegalStateException("Bitte wähle mindestens zwei Teilnehmer aus."),
                    showInErrorSheet = false,
                )
                return@launchAction
            }

            setLoading(PotdAction.START_POTD)
            val result = startPotdAsHostUseCase(
                durationMs = state.endOption.durationMs,
                selectedParticipants = state.selectedParticipants,
            )
            handleResult(PotdAction.START_POTD, result)
        }
    }

    private fun submitVote() {
        launchAction {
            if (!state.isVoteStatusResolved) {
                updateFailureState(PotdAction.SUBMIT_VOTE, IllegalStateException("Vote-Status wird noch geladen."), showInErrorSheet = false)
                return@launchAction
            }

            if (!state.isCurrentUserSelectedParticipant) {
                updateFailureState(PotdAction.SUBMIT_VOTE, IllegalStateException("Du bist nicht freigeschaltet."), showInErrorSheet = false)
                return@launchAction
            }

            if (state.hasUserVoted) {
                updateFailureState(PotdAction.SUBMIT_VOTE, IllegalStateException("Du hast bereits abgestimmt."), showInErrorSheet = false)
                return@launchAction
            }

            val selectedCandidate = state.selectedCandidate
            if (selectedCandidate == null) {
                updateFailureState(PotdAction.SUBMIT_VOTE, IllegalStateException("Bitte wähle einen Spieler aus."), showInErrorSheet = false)
                return@launchAction
            }

            setLoading(PotdAction.SUBMIT_VOTE)
            val result = submitPotdVoteUseCase(selectedCandidate)
            handleResult(PotdAction.SUBMIT_VOTE, result) {
                updateState { copy(hasUserVoted = true, isVoteStatusResolved = true) }
            }
        }
    }

    private fun endPotdAsHost() {
        launchAction {
            if (!state.isCurrentUserHost) {
                updateFailureState(PotdAction.END_POTD, AppFailureException(AppError.NO_PERMISSION, "Nur der Host darf beenden."))
                return@launchAction
            }

            setLoading(PotdAction.END_POTD)
            val result = endPotdAsHostUseCase()
            handleResult(PotdAction.END_POTD, result)
        }
    }

    private fun observePotdState() {
        viewModelScope.launch {
            observePotdStateUseCase().collect { result ->
                result
                    .onSuccess { session ->
                        if (isVotingSessionActive(session.isActive, session.endTimeMs, Clock.System.now().toEpochMilliseconds())) {
                            val candidates =
                                session.selectedParticipants
                                    .filterNot { it == state.currentPlayerName }
                            // Further snapshots of the running round must not undo what the user has selected or voted.
                            val isSameRound = state.isVotingActive && state.currentPotdId == session.potdId
                            updateState {
                                copy(
                                    selectedParticipants = session.selectedParticipants,
                                    voteCandidates = candidates,
                                    selectedCandidate = selectedCandidate?.takeIf { isSameRound && it in candidates },
                                    isVotingActive = true,
                                    currentPotdId = session.potdId,
                                    creatorPlayerName = session.creatorPlayerName,
                                    potdEndTimeMs = session.endTimeMs,
                                    hasUserVoted = isSameRound && hasUserVoted,
                                    isVoteStatusResolved = isSameRound && isVoteStatusResolved,
                                )
                            }
                            resolveHasUserVoted()
                            if (session.endTimeMs > 0) {
                                scheduleSessionExpiry(session.potdId, session.endTimeMs)
                            } else {
                                sessionExpiryJob?.cancel()
                            }
                        } else {
                            updateState {
                                copy(
                                    selectedParticipants = session.selectedParticipants,
                                    voteCandidates = session.selectedParticipants.filterNot { it == currentPlayerName },
                                    selectedCandidate = null,
                                    isVotingActive = false,
                                    currentPotdId = session.potdId,
                                    creatorPlayerName = session.creatorPlayerName,
                                    potdEndTimeMs = 0L,
                                    hasUserVoted = false,
                                    isVoteStatusResolved = true,
                                )
                            }
                            voteStatusJob?.cancel()
                            sessionExpiryJob?.cancel()
                        }
                    }
                    .onFailure { throwable ->
                        updateFailureState(PotdAction.OBSERVE_POTD, throwable)
                    }
            }
        }
    }

    private fun resolveHasUserVoted() {
        voteStatusJob?.cancel()

        voteStatusJob =
            viewModelScope.launch {
                val hasVoted = VoteStatusPolicy.awaitAnswer { hasUserVotedPotdUseCase() }
                updateState {
                    copy(
                        hasUserVoted = hasVoted,
                        isVoteStatusResolved = true,
                    )
                }
            }
    }

    private fun scheduleSessionExpiry(
        potdId: String,
        endTimeMs: Long,
    ) {
        sessionExpiryJob?.cancel()

        sessionExpiryJob =
            viewModelScope.launch {
                val remainingMs = endTimeMs - Clock.System.now().toEpochMilliseconds()
                if (remainingMs > 0) delay(remainingMs.milliseconds)
                updateState {
                    if (currentPotdId != potdId || potdEndTimeMs != endTimeMs) {
                        this
                    } else {
                        copy(isVotingActive = false)
                    }
                }
            }
    }

    private fun setLoading(action: PotdAction) {
        updateState {
            copy(
                actionState = PotdActionState.Loading(action),
                failedAction = null,
            )
        }
    }

    private fun <T> handleResult(
        action: PotdAction,
        result: Result<T>,
        onSuccess: (T) -> Unit = {},
    ) {
        result
            .onSuccess { value ->
                when (action) {
                    PotdAction.START_POTD -> AnalyticsManager.logEvent(PotdAnalyticsEvent.ROUND_STARTED)
                    PotdAction.SUBMIT_VOTE -> AnalyticsManager.logEvent(PotdAnalyticsEvent.VOTE_SUCCEEDED)
                    else -> Unit
                }
                onSuccess(value)
                updateState {
                    copy(
                        actionState = PotdActionState.Success(action),
                    )
                }
            }
            .onFailure { throwable ->
                updateFailureState(action, throwable)
            }
    }

    private var failureCount = 0

    private fun updateFailureState(
        action: PotdAction,
        throwable: Throwable,
        showInErrorSheet: Boolean = true,
    ) {
        updateState {
            copy(
                actionState = PotdActionState.Failure(action),
                failedAction = if (showInErrorSheet) {
                    FailedPotdAction(
                        action,
                        ActionFailure(throwable.toAppError(), ++failureCount),
                    )
                } else {
                    failedAction
                },
            )
        }
    }
}
