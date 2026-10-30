package com.example.ofcapp.presentation.lineup

import com.example.ofcapp.base.BaseEvent

sealed interface LineupEvent : BaseEvent {
    data class ChangeStrikerFilter(val filter: LineupStrikerFilter) : LineupEvent
    data class ChangeFormation(val formation: LineupFormation) : LineupEvent
    data class PositionClicked(val positionId: LineupPositionId) : LineupEvent
    data class PlayerSelected(val player: LineupPlayer) : LineupEvent
    data class RemovePlayerFromPosition(val positionId: LineupPositionId) : LineupEvent
    data object StartEditing : LineupEvent
    data object CancelEditing : LineupEvent
    data object SaveFormation : LineupEvent
    data class SetVisibility(val isPublic: Boolean) : LineupEvent
    data object DismissPlayerSelection : LineupEvent
}
