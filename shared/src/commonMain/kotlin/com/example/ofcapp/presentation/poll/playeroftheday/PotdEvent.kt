package com.example.ofcapp.presentation.poll.playeroftheday

import com.example.ofcapp.base.BaseEvent
import com.example.ofcapp.domain.model.VotingEndOption

sealed interface PotdEvent : BaseEvent {
    data object StartPotdAsHost : PotdEvent

    data object EndPotdAsHost : PotdEvent

    data class ToggleParticipantSelection(val playerName: String) : PotdEvent

    data object SelectAllParticipants : PotdEvent

    data object ClearParticipantSelection : PotdEvent

    data class SelectEndOption(val option: VotingEndOption) : PotdEvent

    data object ResetEndOption : PotdEvent

    data class SelectCandidate(val playerName: String) : PotdEvent

    data object SubmitVote : PotdEvent

    data object ConsumeActionState : PotdEvent
}
