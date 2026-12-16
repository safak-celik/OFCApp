package com.example.clubsrating.feature.account.data

import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.core.auth.firebaseAuthResult
import com.example.clubsrating.core.data.network.FirebaseCallableClient
import com.example.clubsrating.feature.account.domain.AccountCollisionException
import com.example.clubsrating.feature.account.domain.AccountNetworkException
import com.example.clubsrating.feature.account.domain.AccountSessionInvalidException
import com.example.clubsrating.feature.account.domain.CredentialInUseException
import com.example.clubsrating.feature.account.domain.InvalidCredentialsException
import com.example.clubsrating.feature.account.domain.InvalidEmailException
import com.example.clubsrating.feature.account.domain.PersonalAccount
import com.example.clubsrating.feature.account.domain.PersonalAccountRepository
import com.example.clubsrating.feature.account.domain.ProviderCredential
import com.example.clubsrating.feature.account.domain.SignInProvider
import com.example.clubsrating.feature.account.domain.TooManyAttemptsException
import com.example.clubsrating.feature.account.domain.WeakPasswordException
import com.example.clubsrating.feature.account.domain.WrongPasswordException
import com.example.clubsrating.notifications.PersonalPushRegistration
import com.example.clubsrating.notifications.PushNotificationsBridge
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.FirebaseNetworkException
import dev.gitlive.firebase.FirebaseTooManyRequestsException
import dev.gitlive.firebase.auth.AuthCredential
import dev.gitlive.firebase.auth.EmailAuthProvider
import dev.gitlive.firebase.auth.FirebaseAuthInvalidCredentialsException
import dev.gitlive.firebase.auth.FirebaseAuthInvalidUserException
import dev.gitlive.firebase.auth.FirebaseAuthUserCollisionException
import dev.gitlive.firebase.auth.FirebaseAuthWeakPasswordException
import dev.gitlive.firebase.auth.FirebaseUser
import dev.gitlive.firebase.auth.GoogleAuthProvider
import dev.gitlive.firebase.auth.OAuthProvider
import dev.gitlive.firebase.auth.auth

class FirebasePersonalAccountRepository(private val callable: FirebaseCallableClient) : PersonalAccountRepository {
    private val auth get() = Firebase.auth

    override suspend fun currentAccount(refresh: Boolean): Result<PersonalAccount?> = firebaseAuthResult {
        val user = auth.currentUser ?: return@firebaseAuthResult null
        if (user.isAnonymous) return@firebaseAuthResult null
        if (refresh) {
            try {
                user.reload()
                user.getIdToken(forceRefresh = true)
            } catch (_: FirebaseAuthInvalidUserException) {
                // Deleted, disabled or revoked on the server; the cached user on this device is stale.
                throw AccountSessionInvalidException()
            }
        }
        val current = checkNotNull(auth.currentUser) { "The signed-in account changed during refresh." }
        check(current.uid == user.uid && !current.isAnonymous) { "The signed-in account changed during refresh." }
        current.toAccount()
    }.withAccountErrors(RejectedInput.NONE)

    override suspend fun register(
        email: String,
        password: String,
    ): Result<PersonalAccount> = firebaseAuthResult {
        releaseAnonymousSession()
        val user = collisionAsAccountExists(email.trim()) {
            auth.createUserWithEmailAndPassword(email.trim(), password).user
        }
        verifyUser(user).toAccount()
    }.withAccountErrors(RejectedInput.EMAIL)

    override suspend fun signIn(
        email: String,
        password: String,
    ): Result<PersonalAccount> = firebaseAuthResult {
        releaseAnonymousSession()
        val user = auth.signInWithEmailAndPassword(email.trim(), password).user
        verifyUser(user).toAccount()
    }.withAccountErrors(RejectedInput.CREDENTIALS)

    override suspend fun signInWithProvider(credential: ProviderCredential): Result<PersonalAccount> = firebaseAuthResult {
        releaseAnonymousSession()
        collisionAsAccountExists(email = null) {
            when (credential) {
                is ProviderCredential.FirebaseWebFlow -> runFirebaseWebFlow(credential.provider.firebaseId, WebFlowMode.SIGN_IN)
                else -> auth.signInWithCredential(credential.toFirebaseCredential())
            }
        }
        verifyUser(auth.currentUser).toAccount()
    }.withAccountErrors(RejectedInput.NONE)

    override suspend fun linkProvider(
        expectedAccountId: String,
        credential: ProviderCredential,
    ): Result<PersonalAccount> = firebaseAuthResult {
        val user = requirePersonalUser()
        check(user.uid == expectedAccountId) { "The signed-in account changed before linking." }
        try {
            when (credential) {
                is ProviderCredential.FirebaseWebFlow -> runFirebaseWebFlow(credential.provider.firebaseId, WebFlowMode.LINK)
                else -> user.linkWithCredential(credential.toFirebaseCredential())
            }
        } catch (_: FirebaseAuthUserCollisionException) {
            throw CredentialInUseException()
        }
        val linked = verifyUser(auth.currentUser)
        check(linked.uid == expectedAccountId) { "The signed-in account changed during linking." }
        linked.toAccount()
    }.withAccountErrors(RejectedInput.NONE)

    override suspend fun sendVerificationEmail(expectedAccountId: String): Result<Unit> = firebaseAuthResult {
        val user = requirePersonalUser()
        check(user.uid == expectedAccountId) { "The signed-in account changed before verification." }
        user.sendEmailVerification()
        check(verifyUser(user).uid == user.uid) { "The signed-in account changed during verification." }
    }.withAccountErrors(RejectedInput.NONE)

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = firebaseAuthResult {
        try {
            auth.sendPasswordResetEmail(email.trim())
        } catch (_: FirebaseAuthInvalidUserException) {
            // Unknown or disabled account: answer like a success so the screen does not reveal which emails exist.
        }
    }.withAccountErrors(RejectedInput.EMAIL)

    override suspend fun signOut(expectedAccountId: String): Result<Unit> = firebaseAuthResult {
        check(requirePersonalUser().uid == expectedAccountId) { "The signed-in account changed before sign-out." }
        PersonalPushRegistration.unregister(expectedAccountId, callable)
        auth.signOut()
        check(auth.currentUser == null) { "The signed-in account changed during sign-out." }
        PersonalPushRegistration.renewDeviceId()
        PushNotificationsBridge.clearDeliveredNotifications()
    }

    override suspend fun changeEmail(
        expectedAccountId: String,
        currentPassword: String,
        newEmail: String,
    ): Result<Unit> = firebaseAuthResult {
        val user = requirePersonalUser()
        check(user.uid == expectedAccountId) { "The signed-in account changed before changing the email." }
        val email = checkNotNull(user.email) { "The account has no email address." }
        try {
            user.reauthenticate(EmailAuthProvider.credential(email, currentPassword))
        } catch (_: FirebaseAuthInvalidCredentialsException) {
            throw WrongPasswordException()
        }
        check(verifyUser(user).uid == expectedAccountId) { "The signed-in account changed while changing the email." }
        collisionAsAccountExists(newEmail.trim()) { user.verifyBeforeUpdateEmail(newEmail.trim()) }
    }.withAccountErrors(RejectedInput.EMAIL)

    override suspend fun forgetInvalidSession(): Result<Unit> = firebaseAuthResult {
        auth.signOut()
        PersonalPushRegistration.renewDeviceId()
        PushNotificationsBridge.clearDeliveredNotifications()
    }

    // The account screen is only reachable without a legacy team login, so a remaining
    // anonymous Firebase user carries no team session and can be dropped.
    private suspend fun releaseAnonymousSession() {
        val current = auth.currentUser ?: return
        check(current.isAnonymous) { "An existing Firebase session must be resolved before signing in." }
        check(!LoginSessionStore.isLoggedIn) { "A legacy team session is still active." }
        auth.signOut()
        check(auth.currentUser == null) { "The Firebase session changed during sign-in." }
    }

    // With "one account per email", Firebase reports an existing account for this email as a collision.
    // It is surfaced to the user instead of linking automatically.
    private suspend fun <T> collisionAsAccountExists(
        email: String?,
        block: suspend () -> T,
    ): T = try {
        block()
    } catch (error: FirebaseAuthUserCollisionException) {
        throw AccountCollisionException(error.email ?: email)
    }

    private fun requirePersonalUser(): FirebaseUser {
        val user = checkNotNull(auth.currentUser) { "No personal account is signed in." }
        check(!user.isAnonymous) { "The active Firebase session is not a personal account." }
        return user
    }

    private fun verifyUser(user: FirebaseUser?): FirebaseUser {
        val expected = checkNotNull(user) { "Firebase did not return a user." }
        val current = checkNotNull(auth.currentUser) { "The signed-in account changed." }
        check(!expected.isAnonymous && !current.isAnonymous && expected.uid == current.uid) {
            "The signed-in account changed."
        }
        return current
    }
}

private const val PASSWORD_POLICY_ERROR = "PASSWORD_DOES_NOT_MEET_REQUIREMENTS"

/** What a rejected-input error from Firebase refers to for the respective operation. */
private enum class RejectedInput { CREDENTIALS, EMAIL, NONE }

/** Translates Firebase errors into domain errors the UI can explain; anything else stays unchanged. */
private fun <T> Result<T>.withAccountErrors(rejectedInput: RejectedInput): Result<T> {
    val error = exceptionOrNull() ?: return this
    val mapped = when {
        // The project's password policy rejected the password; surfaces as a generic auth error on some platforms.
        error.message?.contains(PASSWORD_POLICY_ERROR) == true -> WeakPasswordException()
        else -> null
    } ?: when (error) {
        is FirebaseNetworkException -> AccountNetworkException()
        is FirebaseTooManyRequestsException -> TooManyAttemptsException()
        // Checked before the general credentials error, which it specializes on Android.
        is FirebaseAuthWeakPasswordException -> WeakPasswordException()
        // Unknown and disabled accounts look like a wrong password, so sign-in does not reveal which emails exist.
        is FirebaseAuthInvalidUserException -> if (rejectedInput == RejectedInput.CREDENTIALS) InvalidCredentialsException() else error
        is FirebaseAuthInvalidCredentialsException -> when (rejectedInput) {
            RejectedInput.CREDENTIALS -> InvalidCredentialsException()
            RejectedInput.EMAIL -> InvalidEmailException()
            RejectedInput.NONE -> error
        }
        else -> error
    }
    return Result.failure(mapped)
}

internal val SignInProvider.firebaseId: String
    get() = when (this) {
        SignInProvider.GOOGLE -> "google.com"
        SignInProvider.APPLE -> "apple.com"
    }

internal fun ProviderCredential.toFirebaseCredential(): AuthCredential = when (this) {
    is ProviderCredential.Google -> {
        require(idToken.isNotBlank()) { "Google identity token is missing." }
        GoogleAuthProvider.credential(idToken, accessToken?.takeIf { it.isNotBlank() })
    }
    is ProviderCredential.Apple -> {
        require(identityToken.isNotBlank() && rawNonce.isNotBlank()) { "Apple identity token or nonce is missing." }
        OAuthProvider.credential(providerId = "apple.com", idToken = identityToken, rawNonce = rawNonce)
    }
    is ProviderCredential.FirebaseWebFlow -> error("Web flows are run by the Firebase SDK.")
}

private fun FirebaseUser.toAccount(): PersonalAccount = PersonalAccount(
    id = uid,
    email = email,
    isEmailVerified = isEmailVerified,
    hasPassword = providerData.any { it.providerId == "password" },
)
