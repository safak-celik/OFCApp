package com.example.clubsrating.feature.team.data

import com.example.clubsrating.feature.team.domain.membership.ActiveTeamRepository
import com.example.clubsrating.feature.team.domain.membership.TeamMembershipRepository
import com.example.clubsrating.feature.team.domain.membership.TeamMembershipSummary
import com.russhwolf.settings.Settings
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsActiveTeamRepository(private val settings: Settings, private val memberships: TeamMembershipRepository) : ActiveTeamRepository {
    private val mutableActiveTeam = MutableStateFlow<TeamMembershipSummary?>(null)
    override val activeTeam: StateFlow<TeamMembershipSummary?> = mutableActiveTeam.asStateFlow()

    override suspend fun select(teamId: String): Result<TeamMembershipSummary> = resultOf {
        val key = checkNotNull(selectionKey()) { "No personal account." }
        val team = checkNotNull(memberships.myTeams().getOrThrow().firstOrNull { it.teamId == teamId }) {
            "Not a member of this team."
        }
        settings.putString(key, team.teamId)
        mutableActiveTeam.value = team
        team
    }

    override suspend fun restore(): Result<TeamMembershipSummary?> = resultOf {
        val key = selectionKey()
        val storedTeamId = key?.let(settings::getStringOrNull)
        if (key == null || storedTeamId == null) {
            mutableActiveTeam.value = null
            return@resultOf null
        }
        val team = memberships.myTeams().getOrThrow().firstOrNull { it.teamId == storedTeamId }
        if (team == null) settings.remove(key)
        mutableActiveTeam.value = team
        team
    }

    override fun clear() {
        selectionKey()?.let(settings::remove)
        mutableActiveTeam.value = null
    }

    // Stored per account so a different account on the same device never inherits the selection.
    private fun selectionKey(): String? = Firebase.auth.currentUser?.takeUnless { it.isAnonymous }?.uid?.let { "active_team_$it" }

    private suspend fun <T> resultOf(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }
}
