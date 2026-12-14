package com.example.ofcapp.feature.account.domain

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
}
