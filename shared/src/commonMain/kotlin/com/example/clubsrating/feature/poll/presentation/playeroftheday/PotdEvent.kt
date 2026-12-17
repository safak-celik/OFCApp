package com.example.clubsrating.feature.poll.presentation.playeroftheday

import com.example.clubsrating.base.BaseEvent
import com.example.clubsrating.feature.poll.domain.model.VotingEndOption

sealed interface PotdEvent : BaseEvent {
    data object StartPotdAsHost : PotdEvent

    data object EndPotdAsHost : PotdEvent

    data class ToggleParticipantSelection(val playerName: String) : PotdEvent

    data object SelectAllParticipants : PotdEvent

    data object ClearParticipantSelection : PotdEvent

    data class SelectEndOption(val option: VotingEndOption) : PotdEvent

    data object ResetEndOption : PotdEvent

    data object RefreshRegisteredPlayers : PotdEvent

    data class SelectCandidate(val playerName: String) : PotdEvent

    data object SubmitVote : PotdEvent

    data object ConsumeActionState : PotdEvent

    data object DismissActionError : PotdEvent
}
