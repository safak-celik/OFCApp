package com.example.ofcapp.screens.availability

import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.utils.Time
import kotlin.time.Clock

enum class AvailabilityAction {
    START_AVAILABILITY,
    SUBMIT_VOTE,
    END_AVAILABILITY,
    OBSERVE_AVAILABILITY,
}

sealed interface AvailabilityActionState {
    data object Idle : AvailabilityActionState

    data class Loading(val action: AvailabilityAction) : AvailabilityActionState

    data class Success(val action: AvailabilityAction) : AvailabilityActionState

    data class Failure(val action: AvailabilityAction, val message: String) : AvailabilityActionState
}

data class AvailabilityViewState(
    val currentPlayerName: String = LoginSessionStore.currentSession?.playerName.orEmpty(),
    val availableParticipants: List<String> = PlayerDirectory.players,
    val selectedHour: Int = Time.hours,
    val selectedMinute: Int = Time.minutes,
    val selectedDateMillis: Long = Clock.System.now().toEpochMilliseconds(),
    val isAvailabilityActive: Boolean = false,
    val currentRoundId: String? = null,
    val scheduledTimeLabel: String = "",
    val selectedParticipants: List<String> = emptyList(),
    val yesVoterNames: List<String> = emptyList(),
    val noVoterNames: List<String> = emptyList(),
    val hasUserVoted: Boolean = false,
    val userVote: Boolean? = null,
    val isCurrentUserHost: Boolean = false,
    val isHostStatusResolved: Boolean = false,
    val actionState: AvailabilityActionState = AvailabilityActionState.Idle,
    val lastErrorMessage: String? = null,
) : BaseViewState {
    val notVotedPlayerNames: List<String>
        get() =
            selectedParticipants
                .distinct()
                .filterNot { playerName -> playerName in yesVoterNames || playerName in noVoterNames }
}
