package com.example.clubsrating.feature.team.presentation.details

import com.example.clubsrating.base.BaseViewState
import com.example.clubsrating.components.error.ActionFailure
import com.example.clubsrating.feature.team.domain.management.TeamMember
import com.example.clubsrating.feature.team.domain.model.TeamRole

internal enum class TeamDetailsMessage { LAST_HOST, NOT_HOST, FOUNDER_PROTECTED, CONFIRMATION_MISMATCH, ERROR }

/** Destructive actions wait for an explicit confirmation in the UI. */
internal sealed interface PendingConfirmation {
    data class RemoveMember(val member: TeamMember) : PendingConfirmation
    data object Leave : PendingConfirmation
    data object DeleteTeam : PendingConfirmation
}

internal data class TeamDetailsViewState(
    val teamId: String = "",
    val teamName: String = "",
    val members: List<TeamMember> = emptyList(),
    val isLoading: Boolean = true,
    val isBusy: Boolean = false,
    val pending: PendingConfirmation? = null,
    val deleteConfirmName: String = "",
    val message: TeamDetailsMessage? = null,
    /** Belongs to [TeamDetailsMessage.ERROR]. */
    val failure: ActionFailure? = null,
    /** The account is no longer part of the team (left or deleted). Consumed by the screen. */
    val isTeamClosed: Boolean = false,
) : BaseViewState {
    val isHost: Boolean get() = members.any { it.isSelf && it.role == TeamRole.HOST }
}

/** Deleting the team additionally needs the exact team name typed (surrounding spaces ignored). */
internal val TeamDetailsViewState.canConfirmPending: Boolean
    get() = !isBusy && (pending != PendingConfirmation.DeleteTeam || deleteConfirmName.trim() == teamName)

/** Hosts remove other members; the own account leaves the team instead. */
internal val TeamMember.canBeRemoved: Boolean
    get() = !isSelf
