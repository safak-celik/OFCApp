package com.example.clubsrating.feature.team.presentation.invitation

import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.feature.team.domain.invitation.CreatedInvitation
import com.example.clubsrating.feature.team.domain.invitation.TeamRoster

internal enum class InvitationMessage { PLAYER_EXISTS, PLAYER_CLAIMED, NOT_HOST, EA_UNAVAILABLE, EA_NOTHING_NEW, ERROR }

/** EA roster names offered for import; all are preselected. */
internal data class EaImportState(val candidates: List<String>, val selected: Set<String>)

internal data class TeamInvitationsViewState(
    val teamId: String = "",
    val teamName: String = "",
    val roster: TeamRoster = TeamRoster(emptyList(), emptyList()),
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    // Shown once; the server only keeps a hash of the code.
    val createdInvitation: CreatedInvitation? = null,
    val createdForPlayer: String = "",
    val message: InvitationMessage? = null,
    /** Belongs to [InvitationMessage.ERROR]. */
    val failure: ActionFailure? = null,
    val eaImport: EaImportState? = null,
    val importedCount: Int? = null,
) : BaseViewState
