package com.example.clubsrating.feature.account.domain

/** A team in which the account is the only host; it is deleted together with the account. */
data class SoleHostTeam(val teamId: String, val displayName: String, val memberCount: Int)

data class AccountDeletionPreview(val soleHostTeams: List<SoleHostTeam>, val membershipCount: Int)

enum class ReauthMethod { PASSWORD, GOOGLE, APPLE }

interface AccountDeletionRepository {
    suspend fun preview(): Result<AccountDeletionPreview>

    /** Sign-in methods of the account that can confirm the deletion. */
    suspend fun reauthMethods(): Result<List<ReauthMethod>>

    suspend fun reauthenticateWithPassword(password: String): Result<Unit>

    suspend fun reauthenticate(credential: ProviderCredential): Result<Unit>

    /**
     * Deletes the account on the server (requires a sign-in within the last minutes) and signs out locally.
     * [soleHostTeamIds] confirms that these teams are deleted with it.
     */
    suspend fun deleteAccount(soleHostTeamIds: List<String>): Result<Unit>
}

/** Revokes the Sign in with Apple token (required by Apple when an account is deleted). */
fun interface AppleTokenRevoker {
    suspend fun revoke(authorizationCode: String): Boolean
}

class RecentSignInRequiredException : Exception("Please sign in again to delete the account.")

class SoleHostTeamsChangedException : Exception("The teams without another host changed. Review them again.")

class WrongPasswordException : Exception("The password is wrong.")
