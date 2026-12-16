package com.example.clubsrating.feature.account.presentation

import com.example.clubsrating.feature.account.domain.AccountDeletionPreview
import com.example.clubsrating.feature.account.domain.AccountDeletionRepository
import com.example.clubsrating.feature.account.domain.PersonalAccount
import com.example.clubsrating.feature.account.domain.PersonalAccountRepository
import com.example.clubsrating.feature.account.domain.ProviderCredential
import com.example.clubsrating.feature.account.domain.ReauthMethod

internal val verifiedAccount = PersonalAccount(id = "uid-1", email = "alex@example.com", isEmailVerified = true)
internal val passwordAccount = verifiedAccount.copy(hasPassword = true)
internal val unverifiedAccount = PersonalAccount(id = "uid-1", email = "alex@example.com", isEmailVerified = false)
internal val googleCredential = ProviderCredential.Google(idToken = "google-token")

/** Behaves like the Firebase session: a successful sign-in or registration becomes the current account. */
internal class FakePersonalAccountRepository(var current: PersonalAccount? = null) : PersonalAccountRepository {
    var currentFailure: Throwable? = null
    var signInResult: Result<PersonalAccount> = Result.success(verifiedAccount)
    var registerResult: Result<PersonalAccount> = Result.success(unverifiedAccount)
    var providerResult: Result<PersonalAccount> = Result.success(verifiedAccount)
    var linkResult: Result<PersonalAccount> = Result.success(verifiedAccount)
    var resetResult: Result<Unit> = Result.success(Unit)
    var verificationResult: Result<Unit> = Result.success(Unit)
    var changeEmailResult: Result<Unit> = Result.success(Unit)
    var signOutResult: Result<Unit> = Result.success(Unit)

    // Simulates a failed request that nevertheless created the account (e.g. connection lost after creation).
    var accountAfterFailedRegistration: PersonalAccount? = null
    val calls = mutableListOf<String>()

    override suspend fun currentAccount(refresh: Boolean): Result<PersonalAccount?> =
        currentFailure?.let { Result.failure(it) } ?: Result.success(current)

    override suspend fun register(
        email: String,
        password: String,
    ): Result<PersonalAccount> {
        calls += "register"
        registerResult.onSuccess { current = it }.onFailure { current = accountAfterFailedRegistration ?: current }
        return registerResult
    }

    override suspend fun signIn(
        email: String,
        password: String,
    ): Result<PersonalAccount> {
        calls += "signIn"
        return signInResult.onSuccess { current = it }
    }

    override suspend fun signInWithProvider(credential: ProviderCredential): Result<PersonalAccount> {
        calls += "provider:${credential.provider}"
        return providerResult.onSuccess { current = it }
    }

    override suspend fun linkProvider(
        expectedAccountId: String,
        credential: ProviderCredential,
    ): Result<PersonalAccount> {
        calls += "link:${credential.provider}"
        return linkResult.onSuccess { current = it }
    }

    override suspend fun sendVerificationEmail(expectedAccountId: String): Result<Unit> {
        calls += "verification"
        return verificationResult
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        calls += "reset"
        return resetResult
    }

    override suspend fun signOut(expectedAccountId: String): Result<Unit> {
        calls += "signOut"
        return signOutResult.onSuccess { current = null }
    }

    override suspend fun changeEmail(
        expectedAccountId: String,
        currentPassword: String,
        newEmail: String,
    ): Result<Unit> {
        calls += "changeEmail:$newEmail"
        return changeEmailResult
    }

    override suspend fun forgetInvalidSession(): Result<Unit> {
        calls += "forget"
        current = null
        currentFailure = null
        return Result.success(Unit)
    }
}

internal class FakeAccountDeletionRepository(
    var previewResult: Result<AccountDeletionPreview> = Result.success(AccountDeletionPreview(emptyList(), membershipCount = 0)),
    var methodsResult: Result<List<ReauthMethod>> = Result.success(listOf(ReauthMethod.PASSWORD)),
) : AccountDeletionRepository {
    var passwordResult: Result<Unit> = Result.success(Unit)
    var providerResult: Result<Unit> = Result.success(Unit)
    var deleteResult: Result<Unit> = Result.success(Unit)
    val deletedTeamIds = mutableListOf<List<String>>()
    val calls = mutableListOf<String>()

    override suspend fun preview(): Result<AccountDeletionPreview> = previewResult

    override suspend fun reauthMethods(): Result<List<ReauthMethod>> = methodsResult

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> {
        calls += "reauth:password"
        return passwordResult
    }

    override suspend fun reauthenticate(credential: ProviderCredential): Result<Unit> {
        calls += "reauth:${credential.provider}"
        return providerResult
    }

    override suspend fun deleteAccount(soleHostTeamIds: List<String>): Result<Unit> {
        calls += "delete"
        deletedTeamIds += soleHostTeamIds
        return deleteResult
    }
}
