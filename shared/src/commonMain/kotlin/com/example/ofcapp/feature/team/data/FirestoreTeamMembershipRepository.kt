package com.example.ofcapp.feature.team.data

import com.example.ofcapp.feature.team.domain.membership.TeamMembershipRepository
import com.example.ofcapp.feature.team.domain.membership.TeamMembershipSummary
import com.example.ofcapp.feature.team.domain.model.TeamRole
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException

class FirestoreTeamMembershipRepository : TeamMembershipRepository {
    override suspend fun myTeams(): Result<List<TeamMembershipSummary>> = try {
        val user = checkNotNull(Firebase.auth.currentUser?.takeUnless { it.isAnonymous }) { "No personal account." }
        val snapshot = Firebase.firestore.collection("account_teams").document(user.uid).collection("memberships")
            .where { "status" equalTo "active" }
            .get()
        Result.success(
            snapshot.documents.map { doc ->
                TeamMembershipSummary(
                    teamId = doc.id,
                    displayName = runCatching { doc.get<String>("displayName") }.getOrNull() ?: doc.id,
                    role = if (runCatching { doc.get<String>("role") }.getOrNull() == "host") TeamRole.HOST else TeamRole.MEMBER,
                    playerId = runCatching { doc.get<String>("playerId") }.getOrNull().orEmpty(),
                    playerName = runCatching { doc.get<String>("playerName") }.getOrNull().orEmpty(),
                )
            }.sortedBy { it.displayName.lowercase() },
        )
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }
}
