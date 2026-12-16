package com.example.clubsrating.feature.account.domain

interface PersonalAccountRepository {
    suspend fun currentAccount(refresh: Boolean = false): Result<PersonalAccount?>

    suspend fun register(
        email: String,
        password: String,
    ): Result<PersonalAccount>

    suspend fun signIn(
        email: String,
        password: String,
    ): Result<PersonalAccount>

    suspend fun signInWithProvider(credential: ProviderCredential): Result<PersonalAccount>

    /**
     * Adds a provider to the signed-in account. Only called after the user signed in with the existing
     * method and explicitly confirmed the link; never triggered by a matching email alone.
     */
    suspend fun linkProvider(
        expectedAccountId: String,
        credential: ProviderCredential,
    ): Result<PersonalAccount>

    suspend fun sendVerificationEmail(expectedAccountId: String): Result<Unit>

    suspend fun sendPasswordResetEmail(email: String): Result<Unit>

    suspend fun signOut(expectedAccountId: String): Result<Unit>

    /**
     * Sends a confirmation link to [newEmail]; the address only changes once that link is opened.
     * Confirms the request with the [currentPassword] first (fresh sign-in required by Firebase).
     */
    suspend fun changeEmail(
        expectedAccountId: String,
        currentPassword: String,
        newEmail: String,
    ): Result<Unit>

    /** Drops a sign-in that is no longer valid on this device only; there is nothing left to clean up on the server. */
    suspend fun forgetInvalidSession(): Result<Unit>
}
