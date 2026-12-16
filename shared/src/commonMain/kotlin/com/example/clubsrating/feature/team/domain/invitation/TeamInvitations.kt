package com.example.clubsrating.feature.team.domain.invitation

data class TeamPlayer(val id: String, val name: String, val isClaimed: Boolean)

enum class InvitationStatus { ACTIVE, REDEEMED, REVOKED, REPLACED }

data class TeamInvitation(val id: String, val playerId: String, val playerName: String, val status: InvitationStatus, val expiresAtMs: Long)

data class TeamRoster(val players: List<TeamPlayer>, val invitations: List<TeamInvitation>) {
    /** EA names that are not in the team yet (case-insensitive), in EA order without duplicates. */
    fun missingPlayers(eaNames: List<String>): List<String> {
        val known = players.mapTo(mutableSetOf()) { it.name.trim().lowercase() }
        return eaNames.map(String::trim).filter { it.isNotEmpty() && known.add(it.lowercase()) }
    }

    fun activeInvitationFor(
        playerId: String,
        nowMs: Long,
    ): TeamInvitation? = invitations.firstOrNull {
        it.playerId == playerId && it.status == InvitationStatus.ACTIVE && it.expiresAtMs > nowMs
    }
}

sealed interface InvitationTarget {
    data class ExistingPlayer(val playerId: String) : InvitationTarget

    data class NewPlayer(val name: String) : InvitationTarget
}

/** The plain code is only available right after creation; the server keeps a hash. */
data class CreatedInvitation(val invitationId: String, val playerId: String, val code: String, val expiresAtMs: Long) {
    override fun toString(): String = "CreatedInvitation(invitationId=$invitationId, playerId=$playerId, code=[redacted])"
}

data class ImportedPlayers(val created: Int, val skipped: Int)

data class JoinedTeam(val teamId: String, val displayName: String, val playerName: String)

interface TeamInvitationRepository {
    suspend fun loadRoster(teamId: String): Result<TeamRoster>

    suspend fun create(
        teamId: String,
        target: InvitationTarget,
    ): Result<CreatedInvitation>

    /** Host-only: creates unclaimed player profiles; names already in the team are skipped by the server. */
    suspend fun importPlayers(
        teamId: String,
        playerNames: List<String>,
    ): Result<ImportedPlayers>

    suspend fun revoke(
        teamId: String,
        invitationId: String,
    ): Result<Unit>

    suspend fun redeem(code: String): Result<JoinedTeam>

    /** Works without an account: the name of the team a valid code belongs to; nothing is redeemed. */
    suspend fun previewTeamName(code: String): Result<String>
}

sealed class TeamInvitationException(message: String) : Exception(message) {
    class InvalidCode : TeamInvitationException("The invitation code is invalid or no longer active.")

    class Expired : TeamInvitationException("The invitation code has expired.")

    class AlreadyMember : TeamInvitationException("This account is already a member of the team.")

    class TooManyAttempts : TeamInvitationException("Too many invalid codes. Try again later.")

    class PlayerAlreadyClaimed : TeamInvitationException("The player profile already belongs to an account.")

    class PlayerExists : TeamInvitationException("A player with this name already exists.")

    class NotHost : TeamInvitationException("Only hosts can manage invitations.")

    class AccountNotVerified : TeamInvitationException("A verified personal account is required.")
}

object InvitationCode {
    private const val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    const val LENGTH = 10

    /** Uppercases and drops spaces/dashes; null if the result cannot be a valid code. */
    fun normalize(input: String): String? {
        val code = input.uppercase().filterNot { it == '-' || it.isWhitespace() }
        return code.takeIf { it.length == LENGTH && it.all(ALPHABET::contains) }
    }

    fun format(code: String): String = if (code.length == LENGTH) "${code.take(5)}-${code.drop(5)}" else code
}
