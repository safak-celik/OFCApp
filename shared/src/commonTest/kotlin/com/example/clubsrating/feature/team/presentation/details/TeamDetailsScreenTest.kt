package com.example.clubsrating.feature.team.presentation.details

import com.example.clubsrating.feature.team.domain.management.TeamMember
import com.example.clubsrating.feature.team.domain.model.TeamRole
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TeamDetailsScreenTest {
    private val sam = TeamMember("b", "Sam", TeamRole.MEMBER, isSelf = false)
    private val state = TeamDetailsViewState(teamId = "pt_common-gen5_111", teamName = "Pro Clubs United", isLoading = false)

    @Test
    fun deletingTheTeamNeedsItsExactName() {
        val deleting = state.copy(pending = PendingConfirmation.DeleteTeam)
        assertFalse(deleting.canConfirmPending)
        assertFalse(deleting.copy(deleteConfirmName = "pro clubs united").canConfirmPending)
        assertTrue(deleting.copy(deleteConfirmName = " Pro Clubs United ").canConfirmPending)
    }

    @Test
    fun otherConfirmationsOnlyWaitForRunningRequests() {
        assertTrue(state.copy(pending = PendingConfirmation.Leave).canConfirmPending)
        assertTrue(state.copy(pending = PendingConfirmation.RemoveMember(sam)).canConfirmPending)
        assertFalse(state.copy(pending = PendingConfirmation.Leave, isBusy = true).canConfirmPending)
    }

    @Test
    fun onlyOtherMembersCanBeRemoved() {
        assertTrue(sam.canBeRemoved)
        assertFalse(sam.copy(isSelf = true).canBeRemoved)
    }
}
