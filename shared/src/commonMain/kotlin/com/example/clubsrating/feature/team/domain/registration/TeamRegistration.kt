package com.example.clubsrating.feature.team.domain.registration

data class EaClub(val eaClubId: String, val platform: String, val name: String) {
    companion object {
        private val TEAM_ID = Regex("^(?:pt|ea)_(common-gen5|common-gen4|nx)_(\\d{1,20})$")

        /** Team ids encode the EA club (`pt_<platform>_<eaClubId>`); null for ids that do not. */
        fun fromTeamId(
            teamId: String,
            name: String,
        ): EaClub? = TEAM_ID.matchEntire(teamId)?.let { match ->
            EaClub(eaClubId = match.groupValues[2], platform = match.groupValues[1], name = name)
        }
    }
}

/** EA club lookup used by the registration; bound to the EA club search in the composition root. */
interface EaClubDirectory {
    suspend fun search(query: String): Result<List<EaClub>>

    suspend fun playerNames(club: EaClub): Result<List<String>>
}

/** Teams the account has registered so far and the most it may have. */
data class RegistrationQuota(val used: Int, val max: Int) {
    val remaining: Int get() = (max - used).coerceAtLeast(0)
    val isFull: Boolean get() = remaining == 0
}

data class RegisteredTeam(val teamId: String, val playerId: String, val displayName: String)

interface PersonalTeamRegistrationRepository {
    /** Server-side and atomic: reserves club and registering email and makes the account host. */
    suspend fun register(
        club: EaClub,
        playerName: String,
    ): Result<RegisteredTeam>

    /** Whether the club is still free; asked when it is picked so a taken club leads to the conflict report right away. */
    suspend fun isClubAvailable(club: EaClub): Result<Boolean>

    /** How many teams this account may still register; shown before the registration starts. */
    suspend fun quota(): Result<RegistrationQuota>

    /** Manual review request for a club that is already registered by someone else. */
    suspend fun reportDispute(
        club: EaClub,
        message: String,
    ): Result<Unit>
}

sealed class TeamRegistrationException(message: String) : Exception(message) {
    class TeamAlreadyRegistered : TeamRegistrationException("This club is already registered.")

    class OwnerAlreadyRegistered : TeamRegistrationException("This account or email already registered a team.")

    class RegistrationUnavailable : TeamRegistrationException("Team registration is not enabled yet.")

    class ClubNotFound : TeamRegistrationException("EA does not know this club.")

    class AccountNotVerified : TeamRegistrationException("A verified personal account is required.")

    class DisputeLimitReached : TeamRegistrationException("Too many open dispute reports.")

    class InvalidInput : TeamRegistrationException("The registration data is invalid.")
}
