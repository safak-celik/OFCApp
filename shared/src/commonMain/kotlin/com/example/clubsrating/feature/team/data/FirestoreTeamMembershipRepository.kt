package com.example.clubsrating.feature.team.data

import com.example.clubsrating.feature.team.domain.membership.TeamMembershipRepository
import com.example.clubsrating.feature.team.domain.membership.TeamMembershipSummary
import com.example.clubsrating.feature.team.domain.membership.TeamSquad
import com.example.clubsrating.feature.team.domain.model.TeamRole
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.Source
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException

class FirestoreTeamMembershipRepository : TeamMembershipRepository {
    override suspend fun isActiveMember(teamId: String): Result<Boolean> = try {
        val user = checkNotNull(Firebase.auth.currentUser?.takeUnless { it.isAnonymous }) { "No personal account." }
        val snapshot = Firebase.firestore.collection("account_teams").document(user.uid).collection("memberships")
            .document(teamId).get(Source.SERVER)
        check(Firebase.auth.currentUser?.uid == user.uid) { "The signed-in account changed." }
        Result.success(snapshot.exists && snapshot.get<String>("status") == "active")
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }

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

    override suspend fun loadSquad(teamId: String): Result<TeamSquad> = try {
        val team = Firebase.firestore.collection("team_registry").document(teamId)
        val teamSnapshot = team.get()
        val players = team.collection("players").get().documents
            .mapNotNull { runCatching { it.get<String>("name") }.getOrNull()?.trim()?.takeIf(String::isNotEmpty) }
        val members = team.collection("members").where { "status" equalTo "active" }.get().documents
        val hosts = members
            .filter { runCatching { it.get<String>("role") }.getOrNull() == "host" }
            .mapNotNull { runCatching { it.get<String>("playerName") }.getOrNull()?.trim()?.takeIf(String::isNotEmpty) }
        val memberNames = members
            .mapNotNull { runCatching { it.get<String>("playerName") }.getOrNull()?.trim()?.takeIf(String::isNotEmpty) }
        Result.success(
            TeamSquad(
                eaClubId = teamSnapshot.get<String>("eaClubId"),
                platform = teamSnapshot.get<String>("platform"),
                playerNames = players.distinct(),
                hostNames = hosts.distinct(),
                memberNames = memberNames.distinct(),
            ),
        )
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }
}
