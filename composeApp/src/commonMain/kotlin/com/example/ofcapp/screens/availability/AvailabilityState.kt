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

/**
 * Zeitauswahl für Verfügbarkeitsprüfung.
 * Verwaltet alle zeitbezogenen Einstellungen zentral.
 */
data class TimeSelection(
    val selectedHour: Int,
    val selectedMinute: Int,
    val selectedDateMillis: Long,
    val scheduledTimeLabel: String,
) {
    companion object {
        fun now(): TimeSelection {
            return TimeSelection(
                selectedHour = Time.hours,
                selectedMinute = Time.minutes,
                selectedDateMillis = Clock.System.now().toEpochMilliseconds(),
                scheduledTimeLabel = "",
            )
        }
    }
}

/**
 * Abstimmungsstatus für die Verfügbarkeitsprüfung.
 * Verwaltet alle abstimmungsbezogenen Flags zentral.
 */
data class VotingAvailabilityStatus(
    val isAvailabilityActive: Boolean,
    val hasUserVoted: Boolean,
    val userVote: Boolean?,
    val yesVoterNames: List<String>,
    val noVoterNames: List<String>,
) {
    companion object {
        fun idle(): VotingAvailabilityStatus {
            return VotingAvailabilityStatus(
                isAvailabilityActive = false,
                hasUserVoted = false,
                userVote = null,
                yesVoterNames = emptyList(),
                noVoterNames = emptyList(),
            )
        }
    }
}

data class AvailabilityViewState(
    val currentPlayerName: String = LoginSessionStore.currentSession?.playerName.orEmpty(),
    val availableParticipants: List<String> = PlayerDirectory.players,
    val selectedParticipants: List<String> = emptyList(),
    val currentRoundId: String? = null,
    val timeSelection: TimeSelection = TimeSelection.now(),
    val votingStatus: VotingAvailabilityStatus = VotingAvailabilityStatus.idle(),
    val isCurrentUserHost: Boolean = false,
    val isHostStatusResolved: Boolean = false,
    val actionState: AvailabilityActionState = AvailabilityActionState.Idle,
    val lastErrorMessage: String? = null,
) : BaseViewState {
    val notVotedPlayerNames: List<String>
        get() =
            selectedParticipants
                .distinct()
                .filterNot { playerName -> playerName in votingStatus.yesVoterNames || playerName in votingStatus.noVoterNames }
}
