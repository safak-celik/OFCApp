package com.example.ofcapp.feature.poll.presentation.playeroftheday

import com.example.ofcapp.base.BaseEvent
import com.example.ofcapp.feature.poll.domain.model.VotingEndOption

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
