package com.example.clubsrating.feature.team.data

import com.example.clubsrating.core.data.network.FirebaseCallableClient
import com.example.clubsrating.core.data.network.FirebaseCallableException
import com.example.clubsrating.feature.team.domain.management.TeamManagementException
import com.example.clubsrating.feature.team.domain.management.TeamManagementRepository
import com.example.clubsrating.feature.team.domain.management.TeamMember
import com.example.clubsrating.feature.team.domain.model.TeamRole
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

class FirebaseTeamManagementRepository(private val callable: FirebaseCallableClient) : TeamManagementRepository {
    override suspend fun loadMembers(teamId: String): Result<List<TeamMember>> = result {
        val self = Firebase.auth.currentUser?.uid
        Firebase.firestore.collection("team_registry").document(teamId).collection("members")
            .where { "status" equalTo "active" }
            .get().documents.map { doc ->
                TeamMember(
                    accountId = doc.id,
                    playerName = runCatching { doc.get<String>("playerName") }.getOrNull().orEmpty(),
                    role = if (runCatching { doc.get<String>("role") }.getOrNull() == "host") TeamRole.HOST else TeamRole.MEMBER,
                    isSelf = doc.id == self,
                )
            }.sortedWith(compareBy({ it.role != TeamRole.HOST }, { it.playerName.lowercase() }))
    }

    override suspend fun setRole(
        teamId: String,
        accountId: String,
        role: TeamRole,
    ): Result<Unit> = call(
        "setTeamMemberRole",
        buildJsonObject {
            put("teamId", teamId)
            put("memberId", accountId)
            put("role", if (role == TeamRole.HOST) "host" else "member")
        },
    )

    override suspend fun removeMember(
        teamId: String,
        accountId: String,
    ): Result<Unit> = call(
        "removeTeamMember",
        buildJsonObject {
            put("teamId", teamId)
            put("memberId", accountId)
        },
    )

    override suspend fun leave(teamId: String): Result<Unit> {
        val self = Firebase.auth.currentUser?.uid ?: return Result.failure(IllegalStateException("No personal account."))
        return removeMember(teamId, self)
    }

    override suspend fun deleteTeam(
        teamId: String,
        confirmName: String,
    ): Result<Unit> = call(
        "deleteTeam",
        buildJsonObject {
            put("teamId", teamId)
            put("confirmName", confirmName.trim())
        },
    )

    private suspend fun call(
        name: String,
        data: JsonObject,
    ): Result<Unit> = result { callable.call(name, data) }.map { }

    private suspend fun <T> result(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (error: CancellationException) {
        throw error
    } catch (error: FirebaseCallableException) {
        Result.failure(
            when (error.reason) {
                "last-host" -> TeamManagementException.LastHost()
                "not-host", "team-not-found" -> TeamManagementException.NotHost()
                "founder-protected" -> TeamManagementException.FounderProtected()
                "confirmation-mismatch" -> TeamManagementException.ConfirmationMismatch()
                else -> error
            },
        )
    } catch (error: Exception) {
        Result.failure(error)
    }
}
