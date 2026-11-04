package com.example.ofcapp.presentation.poll

import com.example.ofcapp.base.BaseEvent
import com.example.ofcapp.domain.model.VotingEndOption

sealed interface PollEvent : BaseEvent {
    data object StartPollAsHost : PollEvent

    data object EndPollAsHost : PollEvent

    data object ResetAllRatingsAsHost : PollEvent

    data class ToggleParticipantSelection(val playerName: String) : PollEvent

    data object SelectAllParticipants : PollEvent

    data object ClearParticipantSelection : PollEvent

    data class SelectEndOption(val option: VotingEndOption) : PollEvent

    data object ResetEndOption : PollEvent

    data class SubmitRatings(val ratings: Map<String, Int>) : PollEvent

    data object RefreshVoteStatus : PollEvent

    data object RefreshHostStatus : PollEvent

    data object ConsumeActionState : PollEvent
}
