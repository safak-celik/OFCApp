package com.example.clubsrating.presentation.lineup

import com.example.clubsrating.base.BaseEvent

sealed interface LineupEvent : BaseEvent {
    data class ChangeStrikerFilter(val filter: LineupStrikerFilter) : LineupEvent
    data class ChangeFormation(val formation: LineupFormation) : LineupEvent
    data class PositionClicked(val positionId: LineupPositionId) : LineupEvent
    data class PlayerSelected(val player: LineupPlayer) : LineupEvent
    data class RemovePlayerFromPosition(val positionId: LineupPositionId) : LineupEvent
    data object StartEditing : LineupEvent
    data object ShareLineup : LineupEvent
    data object ShareLineupFinished : LineupEvent
    data object CancelEditing : LineupEvent
    data object SaveFormation : LineupEvent
    data class SetVisibility(val isPublic: Boolean) : LineupEvent
    data object DismissPlayerSelection : LineupEvent
    data class OpenPreset(val presetId: String?) : LineupEvent
    data class ShowPresetNameDialog(val dialog: LineupNameDialog) : LineupEvent
    data class ChangePresetName(val name: String) : LineupEvent
    data object SavePresetName : LineupEvent
    data object DismissPresetNameDialog : LineupEvent
    data object ActivatePreset : LineupEvent
    data object DeletePreset : LineupEvent
    data object ConfirmPendingAction : LineupEvent
    data object DismissPendingAction : LineupEvent
    data object RetryLineup : LineupEvent
    data object RetryPresets : LineupEvent
    data object DismissVisibilityError : LineupEvent
    data class OpenEditorPanel(val panel: LineupEditorPanel) : LineupEvent
    data object CloseEditorPanel : LineupEvent
}
