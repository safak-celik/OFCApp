package com.example.clubsrating.feature.team.data

import com.example.clubsrating.core.data.network.FirebaseCallableClient
import com.example.clubsrating.core.data.network.FirebaseCallableException
import com.example.clubsrating.feature.team.domain.registration.EaClub
import com.example.clubsrating.feature.team.domain.registration.PersonalTeamRegistrationRepository
import com.example.clubsrating.feature.team.domain.registration.RegisteredTeam
import com.example.clubsrating.feature.team.domain.registration.RegistrationQuota
import com.example.clubsrating.feature.team.domain.registration.TeamRegistrationException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

class FirebaseTeamRegistrationRepository(private val callable: FirebaseCallableClient) : PersonalTeamRegistrationRepository {
    override suspend fun register(
        club: EaClub,
        playerName: String,
    ): Result<RegisteredTeam> = callableResult {
        val result = callable.call(
            "registerPersonalTeam",
            buildJsonObject {
                put("eaClubId", club.eaClubId)
                put("platform", club.platform)
                put("displayName", club.name)
                put("playerName", playerName.trim())
            },
        ).jsonObject
        RegisteredTeam(
            teamId = checkNotNull(result["teamId"]?.jsonPrimitive?.contentOrNull) { "teamId missing" },
            playerId = checkNotNull(result["playerId"]?.jsonPrimitive?.contentOrNull) { "playerId missing" },
            displayName = result["displayName"]?.jsonPrimitive?.contentOrNull ?: club.name,
        )
    }

    override suspend fun isClubAvailable(club: EaClub): Result<Boolean> = callableResult {
        val result = callable.call(
            "checkTeamAvailability",
            buildJsonObject {
                put("eaClubId", club.eaClubId)
                put("platform", club.platform)
            },
        ).jsonObject
        checkNotNull(result["available"]?.jsonPrimitive?.booleanOrNull) { "available missing" }
    }

    override suspend fun quota(): Result<RegistrationQuota> = callableResult {
        val result = callable.call("getTeamRegistrationQuota", buildJsonObject { }).jsonObject
        RegistrationQuota(
            used = checkNotNull(result["used"]?.jsonPrimitive?.intOrNull) { "used missing" },
            max = checkNotNull(result["max"]?.jsonPrimitive?.intOrNull) { "max missing" },
        )
    }

    override suspend fun reportDispute(
        club: EaClub,
        message: String,
    ): Result<Unit> = callableResult {
        callable.call(
            "reportTeamDispute",
            buildJsonObject {
                put("eaClubId", club.eaClubId)
                put("platform", club.platform)
                put("message", message.trim())
            },
        )
        Unit
    }

    private suspend fun <T> callableResult(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (error: CancellationException) {
        throw error
    } catch (error: FirebaseCallableException) {
        Result.failure(error.toDomain())
    } catch (error: Exception) {
        Result.failure(error)
    }
}

private fun FirebaseCallableException.toDomain(): Exception = when (reason) {
    "team-already-registered" -> TeamRegistrationException.TeamAlreadyRegistered()
    "owner-already-registered" -> TeamRegistrationException.OwnerAlreadyRegistered()
    "registration-unavailable" -> TeamRegistrationException.RegistrationUnavailable()
    "ea-club-not-found" -> TeamRegistrationException.ClubNotFound()
    "unauthenticated" -> TeamRegistrationException.AccountNotVerified()
    "dispute-limit" -> TeamRegistrationException.DisputeLimitReached()
    "invalid-argument" -> TeamRegistrationException.InvalidInput()
    else -> this
}
