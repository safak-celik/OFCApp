package com.example.clubsrating.feature.team.data

import com.example.clubsrating.core.data.network.FirebaseCallableClient
import com.example.clubsrating.core.data.network.FirebaseCallableException
import com.example.clubsrating.feature.team.domain.invitation.CreatedInvitation
import com.example.clubsrating.feature.team.domain.invitation.ImportedPlayers
import com.example.clubsrating.feature.team.domain.invitation.InvitationStatus
import com.example.clubsrating.feature.team.domain.invitation.InvitationTarget
import com.example.clubsrating.feature.team.domain.invitation.JoinedTeam
import com.example.clubsrating.feature.team.domain.invitation.TeamInvitation
import com.example.clubsrating.feature.team.domain.invitation.TeamInvitationException
import com.example.clubsrating.feature.team.domain.invitation.TeamInvitationRepository
import com.example.clubsrating.feature.team.domain.invitation.TeamPlayer
import com.example.clubsrating.feature.team.domain.invitation.TeamRoster
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

class FirebaseTeamInvitationRepository(private val callable: FirebaseCallableClient) : TeamInvitationRepository {
    override suspend fun loadRoster(teamId: String): Result<TeamRoster> = result {
        val team = Firebase.firestore.collection("team_registry").document(teamId)
        val players = team.collection("players").get().documents.map { doc ->
            TeamPlayer(
                id = doc.id,
                name = runCatching { doc.get<String>("name") }.getOrNull().orEmpty(),
                isClaimed = !runCatching { doc.get<String?>("accountId") }.getOrNull().isNullOrBlank(),
            )
        }.sortedBy { it.name.lowercase() }
        val invitations = team.collection("invitations").get().documents.mapNotNull { doc ->
            val status = when (runCatching { doc.get<String>("status") }.getOrNull()) {
                "active" -> InvitationStatus.ACTIVE
                "redeemed" -> InvitationStatus.REDEEMED
                "revoked" -> InvitationStatus.REVOKED
                "replaced" -> InvitationStatus.REPLACED
                else -> return@mapNotNull null
            }
            TeamInvitation(
                id = doc.id,
                playerId = runCatching { doc.get<String>("playerId") }.getOrNull().orEmpty(),
                playerName = runCatching { doc.get<String>("playerName") }.getOrNull().orEmpty(),
                status = status,
                expiresAtMs = runCatching { doc.get<Long>("expiresAtMs") }.getOrNull() ?: 0L,
            )
        }
        TeamRoster(players, invitations)
    }

    override suspend fun create(
        teamId: String,
        target: InvitationTarget,
    ): Result<CreatedInvitation> = result {
        val response = callable.call(
            "createTeamInvitation",
            buildJsonObject {
                put("teamId", teamId)
                when (target) {
                    is InvitationTarget.ExistingPlayer -> put("playerId", target.playerId)
                    is InvitationTarget.NewPlayer -> put("playerName", target.name.trim())
                }
            },
        ).jsonObject
        CreatedInvitation(
            invitationId = response.string("invitationId"),
            playerId = response.string("playerId"),
            code = response.string("code"),
            expiresAtMs = checkNotNull(response["expiresAtMs"]?.jsonPrimitive?.longOrNull) { "expiresAtMs missing" },
        )
    }

    override suspend fun importPlayers(
        teamId: String,
        playerNames: List<String>,
    ): Result<ImportedPlayers> = result {
        val response = callable.call(
            "importTeamPlayers",
            buildJsonObject {
                put("teamId", teamId)
                putJsonArray("playerNames") { playerNames.forEach { add(it.trim()) } }
            },
        ).jsonObject
        ImportedPlayers(
            created = response["created"]?.jsonPrimitive?.intOrNull ?: 0,
            skipped = response["skipped"]?.jsonPrimitive?.intOrNull ?: 0,
        )
    }

    override suspend fun revoke(
        teamId: String,
        invitationId: String,
    ): Result<Unit> = result {
        callable.call(
            "revokeTeamInvitation",
            buildJsonObject {
                put("teamId", teamId)
                put("invitationId", invitationId)
            },
        )
        Unit
    }

    override suspend fun redeem(code: String): Result<JoinedTeam> = result {
        val response = callable.call("redeemTeamInvitation", buildJsonObject { put("code", code) }).jsonObject
        JoinedTeam(
            teamId = response.string("teamId"),
            displayName = response.string("displayName"),
            playerName = response.string("playerName"),
        )
    }

    override suspend fun previewTeamName(code: String): Result<String> = result {
        callable.call("previewTeamInvitation", buildJsonObject { put("code", code) }, signedIn = false).jsonObject.string("teamName")
    }

    private suspend fun <T> result(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (error: CancellationException) {
        throw error
    } catch (error: FirebaseCallableException) {
        Result.failure(error.toDomain())
    } catch (error: Exception) {
        Result.failure(error)
    }
}

private fun JsonObject.string(key: String): String = checkNotNull(this[key]?.jsonPrimitive?.contentOrNull) { "$key missing" }

private fun FirebaseCallableException.toDomain(): Exception = when (reason) {
    "invitation-invalid" -> TeamInvitationException.InvalidCode()
    "invitation-expired" -> TeamInvitationException.Expired()
    "already-member" -> TeamInvitationException.AlreadyMember()
    "too-many-attempts" -> TeamInvitationException.TooManyAttempts()
    "player-already-claimed" -> TeamInvitationException.PlayerAlreadyClaimed()
    "player-exists" -> TeamInvitationException.PlayerExists()
    "not-host", "team-not-found" -> TeamInvitationException.NotHost()
    "unauthenticated" -> TeamInvitationException.AccountNotVerified()
    else -> this
}
