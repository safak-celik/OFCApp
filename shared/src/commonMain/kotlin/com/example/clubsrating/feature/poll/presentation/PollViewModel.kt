package com.example.clubsrating.feature.poll.presentation

import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.viewModelScope
import com.example.clubsrating.analytics.AnalyticsManager
import com.example.clubsrating.analytics.PollAnalyticsEvent
import com.example.clubsrating.auth.LoginSessionStore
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
import com.example.clubsrating.feature.poll.domain.usecase.poll.EndPollUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.HasUserVotedUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.IsCurrentUserHostUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.ObservePollStateUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.ResetAllRatingsAsHostUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.StartPollAsHostUseCase
import com.example.clubsrating.feature.poll.domain.usecase.poll.SubmitRatingsUseCase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds

class PollViewModel(
    private val restoreSessionUseCase: RestoreSessionUseCase,
    private val startPollAsHostUseCase: StartPollAsHostUseCase,
    private val submitRatingsUseCase: SubmitRatingsUseCase,
    private val observePollStateUseCase: ObservePollStateUseCase,
    private val endPollUseCase: EndPollUseCase,
    private val resetAllRatingsAsHostUseCase: ResetAllRatingsAsHostUseCase,
    private val hasUserVotedUseCase: HasUserVotedUseCase,
    private val isCurrentUserHostUseCase: IsCurrentUserHostUseCase,
    private val registeredPlayersRefresher: RegisteredPlayersRefresher = RegisteredPlayersRefresher {},
) : BaseViewModel<PollViewState, PollEvent>(
    initialState = PollViewState(),
) {
    private var sessionExpiryJob: Job? = null
    private var voteStatusJob: Job? = null
    private var participantsObserverJob: Job? = null
    private var hostStatusJob: Job? = null

    init {
        observeAvailableParticipants()
        observeHostStatus()
        observeRegisteredPlayers()
        observePollState()
    }

    // Hier landen alle Events, die aus der UI (Compose) abgefeuert werden
    override fun onEvent(event: PollEvent) {
        when (event) {
            PollEvent.StartPollAsHost -> startPollAsHost()
            PollEvent.EndPollAsHost -> endPollAsHost()
            PollEvent.ResetAllRatingsAsHost -> resetAllRatingsAsHost()
            is PollEvent.ToggleParticipantSelection -> toggleParticipantSelection(event.playerName)
            PollEvent.SelectAllParticipants -> selectAllParticipants()
            PollEvent.ClearParticipantSelection -> clearParticipantSelection()
            is PollEvent.SelectEndOption -> {
                if (state.canEditParticipants) updateState { copy(endOption = event.option) }
            }
            PollEvent.ResetEndOption -> updateState { copy(endOption = VotingEndOption.AFTER_FIVE_MINUTES) }
            is PollEvent.SubmitRatings -> submitRatings(event.ratings)
            PollEvent.RefreshVoteStatus -> refreshVoteStatus()
            PollEvent.RefreshHostStatus -> resolveHostStatus()
            PollEvent.RefreshRegisteredPlayers -> refreshRegisteredPlayers()
            PollEvent.ConsumeActionState -> consumeActionState()
            PollEvent.DismissActionError -> updateState { copy(failedAction = null) }
        }
    }

    private fun refreshVoteStatus() {
        if (!state.votingStatus.isVotingActive) {
            updateState {
                copy(
                    votingStatus = state.votingStatus.copy(
                        hasUserVoted = false,
                        isVoteStatusResolved = true,
                    ),
                )
            }
            return
        }
        resolveHasUserVoted()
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

    private fun observeAvailableParticipants() {
        participantsObserverJob?.cancel()
        participantsObserverJob =
            viewModelScope.launch {
                PlayerDirectory.observeCurrentClubPlayers().collect { players ->
                    updateState {
                        val normalizedAvailable = players.distinct()
                        val hadNoParticipantsBefore = availableParticipants.isEmpty()
                        val normalizedSelected =
                            selectedParticipants
                                .filter { it in normalizedAvailable }
                                .distinct()

                        val nextSelectedParticipants =
                            if (!votingStatus.isVotingActive &&
                                hadNoParticipantsBefore &&
                                normalizedSelected.isEmpty() &&
                                normalizedAvailable.isNotEmpty()
                            ) {
                                normalizedAvailable
                            } else {
                                normalizedSelected
                            }

                        copy(
                            availableParticipants = normalizedAvailable,
                            selectedParticipants = nextSelectedParticipants,
                        )
                    }
                }
            }
    }

    private fun observeHostStatus() {
        viewModelScope.launch {
            combine(
                snapshotFlow { LoginSessionStore.currentSession },
                PlayerDirectory.observeCurrentClubHosts(),
            ) { sessionContext, hosts -> sessionContext to hosts }
                .collect { resolveHostStatus() }
        }
    }

    private fun resolveHostStatus() {
        hostStatusJob?.cancel()
        updateState { copy(isCurrentUserHost = false, isHostStatusResolved = false, hostStatusFailure = null) }
        hostStatusJob = viewModelScope.launch {
            val sessionResult = restoreSessionUseCase()
            coroutineContext.ensureActive()
            val session = sessionResult.getOrElse {
                updateHostStatusFailure(it)
                return@launch
            }
            if (session == null) {
                updateHostStatusFailure(IllegalStateException("Deine Sitzung ist nicht verfügbar. Bitte melde dich erneut an."))
                return@launch
            }
            val hostResult = isCurrentUserHostUseCase()
            coroutineContext.ensureActive()
            hostResult
                .onSuccess { isHost ->
                    updateState {
                        copy(
                            currentPlayerName = session.playerName,
                            isCurrentUserHost = isHost,
                            isHostStatusResolved = true,
                            hostStatusFailure = null,
                        )
                    }
                }
                .onFailure { updateHostStatusFailure(it) }
        }
    }

    private fun updateHostStatusFailure(throwable: Throwable) {
        if (throwable is CancellationException) throw throwable
        println("Fehler bei Host-Prüfung: ${throwable.message}")
        updateState {
            copy(isCurrentUserHost = false, isHostStatusResolved = true, hostStatusFailure = throwable.toAppError())
        }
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
                actionState = PollActionState.Idle,
            )
        }
    }

    private fun startPollAsHost() {
        launchAction {
            if (!state.isHostStatusResolved) {
                updateFailureState(
                    PollAction.START_POLL,
                    IllegalStateException("Host-Status wird noch geladen. Bitte kurz warten."),
                    showInErrorSheet = false,
                )
                return@launchAction
            }

            if (!state.isCurrentUserHost) {
                updateFailureState(
                    PollAction.START_POLL,
                    AppFailureException(AppError.NO_PERMISSION, "Nur der Host darf eine neue Runde starten."),
                )
                return@launchAction
            }

            setLoading(PollAction.START_POLL)

            if (state.selectedParticipants.isEmpty()) {
                updateFailureState(
                    PollAction.START_POLL,
                    IllegalStateException("Bitte wähle mindestens einen Teilnehmer für die Umfrage aus."),
                    showInErrorSheet = false,
                )
                return@launchAction
            }

            val result = startPollAsHostUseCase(
                durationMs = state.endOption.durationMs,
                selectedParticipants = state.selectedParticipants,
            )
            handleResult(action = PollAction.START_POLL, result = result) { endTimeMs ->
                println("Umfrage erfolgreich gestartet bis: $endTimeMs")
            }
        }
    }

    private fun endPollAsHost() {
        launchAction {
            if (!state.isCurrentUserHost) {
                updateFailureState(
                    PollAction.END_POLL,
                    AppFailureException(AppError.NO_PERMISSION, "Nur der Host darf die Umfrage beenden."),
                )
                return@launchAction
            }

            setLoading(PollAction.END_POLL)
            val result = endPollUseCase()
            handleResult(PollAction.END_POLL, result)
        }
    }

    private fun resetAllRatingsAsHost() {
        launchAction {
            if (!state.isCurrentUserHost) {
                updateFailureState(
                    PollAction.RESET_RATINGS,
                    AppFailureException(AppError.NO_PERMISSION, "Nur der Host darf alle Bewertungen löschen."),
                )
                return@launchAction
            }

            setLoading(PollAction.RESET_RATINGS)
            val result = resetAllRatingsAsHostUseCase()
            handleResult(PollAction.RESET_RATINGS, result) {
                updateState {
                    copy(
                        votingStatus = state.votingStatus.copy(
                            hasUserVoted = false,
                            isVoteStatusResolved = true,
                        ),
                    )
                }
            }
        }
    }

    private fun submitRatings(ratingsMap: Map<String, Int>) {
        launchAction {
            if (!state.votingStatus.isVoteStatusResolved) {
                updateFailureState(
                    PollAction.SUBMIT_RATINGS,
                    IllegalStateException("Vote-Status wird noch geladen. Bitte kurz warten."),
                    showInErrorSheet = false,
                )
                return@launchAction
            }

            if (state.votingStatus.isVotingActive && state.votingStatus.hasUserVoted) {
                updateFailureState(
                    PollAction.SUBMIT_RATINGS,
                    IllegalStateException("Du hast bereits abgestimmt."),
                    showInErrorSheet = false,
                )
                return@launchAction
            }

            setLoading(PollAction.SUBMIT_RATINGS)

            val result = submitRatingsUseCase(ratingsMap)
            handleResult(action = PollAction.SUBMIT_RATINGS, result = result) {
                updateState {
                    copy(
                        votingStatus = state.votingStatus.copy(
                            hasUserVoted = true,
                            isVoteStatusResolved = true,
                        ),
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
                        if (isVotingSessionActive(pollSession.isActive, pollSession.endTimeMs, Clock.System.now().toEpochMilliseconds())) {
                            val isNewRound = state.currentPollId != pollSession.pollId
                            // Sofort: Setze isVotingActive, aber resolveHasUserVoted weiterhin async
                            updateState {
                                copy(
                                    selectedParticipants = pollSession.selectedParticipants,
                                    currentPollId = pollSession.pollId,
                                    creatorPlayerName = pollSession.creatorPlayerName,
                                    pollEndTimeMs = pollSession.endTimeMs,
                                    votingStatus = state.votingStatus.copy(
                                        isVotingActive = true,
                                        hasUserVoted = !isNewRound && state.votingStatus.hasUserVoted,
                                        isVoteStatusResolved = !isNewRound && state.votingStatus.isVoteStatusResolved,
                                    ),
                                )
                            }
                            // Parallel: Vote-Status auflösen
                            resolveHasUserVoted()
                            if (pollSession.endTimeMs > 0) {
                                scheduleSessionExpiry(pollSession.pollId, pollSession.endTimeMs)
                            } else {
                                sessionExpiryJob?.cancel()
                            }
                        } else {
                            updateState {
                                copy(
                                    selectedParticipants = pollSession.selectedParticipants,
                                    currentPollId = pollSession.pollId,
                                    creatorPlayerName = pollSession.creatorPlayerName,
                                    pollEndTimeMs = 0L,
                                    votingStatus = VotingStatus.idle(),
                                )
                            }
                            voteStatusJob?.cancel()
                            sessionExpiryJob?.cancel()
                        }
                    }
                    .onFailure { throwable ->
                        updateFailureState(PollAction.OBSERVE_POLL, throwable)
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
                        votingStatus = state.votingStatus.copy(
                            hasUserVoted = hasVoted,
                            isVoteStatusResolved = true,
                        ),
                    )
                }
            }
    }

    private fun scheduleSessionExpiry(
        pollId: String,
        endTimeMs: Long,
    ) {
        sessionExpiryJob?.cancel()

        sessionExpiryJob =
            viewModelScope.launch {
                val remainingMs = endTimeMs - Clock.System.now().toEpochMilliseconds()
                if (remainingMs > 0) delay(remainingMs.milliseconds)
                updateState {
                    if (currentPollId != pollId || pollEndTimeMs != endTimeMs) {
                        this
                    } else {
                        copy(
                            votingStatus = votingStatus.copy(isVotingActive = false),
                        )
                    }
                }
            }
    }

    private fun setLoading(action: PollAction) {
        updateState {
            copy(
                actionState = PollActionState.Loading(action),
                failedAction = null,
            )
        }
    }

    private fun <T> handleResult(
        action: PollAction,
        result: Result<T>,
        onSuccess: (T) -> Unit = {},
    ) {
        result
            .onSuccess { value ->
                if (action == PollAction.START_POLL) AnalyticsManager.logEvent(PollAnalyticsEvent.ROUND_STARTED)
                onSuccess(value)
                updateState {
                    copy(
                        actionState = PollActionState.Success(action),
                    )
                }
            }
            .onFailure { throwable ->
                updateFailureState(action, throwable)
            }
    }

    private var failureCount = 0

    private fun updateFailureState(
        action: PollAction,
        throwable: Throwable,
        showInErrorSheet: Boolean = true,
    ) {
        val message = throwable.message ?: "Unbekannter Fehler"
        println("Fehler bei $action: $message")

        updateState {
            copy(
                actionState = PollActionState.Failure(action),
                failedAction = if (showInErrorSheet) {
                    FailedPollAction(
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
