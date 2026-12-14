package com.example.ofcapp.feature.team.presentation.details

import com.example.ofcapp.base.BaseViewState
import com.example.ofcapp.feature.team.domain.management.TeamMember
import com.example.ofcapp.feature.team.domain.model.TeamRole

internal enum class TeamDetailsMessage { LAST_HOST, NOT_HOST, CONFIRMATION_MISMATCH, ERROR }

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
    /** The account is no longer part of the team (left or deleted). Consumed by the screen. */
    val isTeamClosed: Boolean = false,
) : BaseViewState {
    val isHost: Boolean get() = members.any { it.isSelf && it.role == TeamRole.HOST }
}
