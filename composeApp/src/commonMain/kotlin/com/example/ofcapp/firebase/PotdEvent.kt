package com.example.ofcapp.firebase

import com.example.ofcapp.base.BaseEvent

sealed interface PotdEvent : BaseEvent {
    data object StartPotdAsHost : PotdEvent

    data object EndPotdAsHost : PotdEvent

    data class ToggleParticipantSelection(val playerName: String) : PotdEvent

    data object SelectAllParticipants : PotdEvent

    data object ClearParticipantSelection : PotdEvent

    data class SelectCandidate(val playerName: String) : PotdEvent

    data object SubmitVote : PotdEvent

    data object ConsumeActionState : PotdEvent
}
