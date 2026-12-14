package com.example.ofcapp.feature.account.data

import com.example.ofcapp.auth.LoginSessionStore
import com.example.ofcapp.core.auth.firebaseAuthResult
import com.example.ofcapp.feature.account.domain.AccountCollisionException
import com.example.ofcapp.feature.account.domain.CredentialInUseException
import com.example.ofcapp.feature.account.domain.PersonalAccount
import com.example.ofcapp.feature.account.domain.PersonalAccountRepository
import com.example.ofcapp.feature.account.domain.ProviderCredential
import com.example.ofcapp.feature.account.domain.SignInProvider
import com.example.ofcapp.notifications.PersonalPushRegistration
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.AuthCredential
import dev.gitlive.firebase.auth.FirebaseAuthUserCollisionException
import dev.gitlive.firebase.auth.FirebaseUser
import dev.gitlive.firebase.auth.GoogleAuthProvider
import dev.gitlive.firebase.auth.OAuthProvider
import dev.gitlive.firebase.auth.auth

class FirebasePersonalAccountRepository : PersonalAccountRepository {
    private val auth get() = Firebase.auth

    override suspend fun currentAccount(refresh: Boolean): Result<PersonalAccount?> = firebaseAuthResult {
        val user = auth.currentUser ?: return@firebaseAuthResult null
        if (user.isAnonymous) return@firebaseAuthResult null
        if (refresh) {
            user.reload()
            user.getIdToken(forceRefresh = true)
        }
        val current = checkNotNull(auth.currentUser) { "The signed-in account changed during refresh." }
        check(current.uid == user.uid && !current.isAnonymous) { "The signed-in account changed during refresh." }
        current.toAccount()
    }

    override suspend fun register(
        email: String,
        password: String,
    ): Result<PersonalAccount> = firebaseAuthResult {
        releaseAnonymousSession()
        val user = collisionAsAccountExists(email.trim()) {
            auth.createUserWithEmailAndPassword(email.trim(), password).user
        }
        verifyUser(user).toAccount()
    }

    override suspend fun signIn(
        email: String,
        password: String,
    ): Result<PersonalAccount> = firebaseAuthResult {
        releaseAnonymousSession()
        val user = auth.signInWithEmailAndPassword(email.trim(), password).user
        verifyUser(user).toAccount()
    }

    override suspend fun signInWithProvider(credential: ProviderCredential): Result<PersonalAccount> = firebaseAuthResult {
        releaseAnonymousSession()
        collisionAsAccountExists(email = null) {
            when (credential) {
                is ProviderCredential.FirebaseWebFlow -> runFirebaseWebFlow(credential.provider.firebaseId, WebFlowMode.SIGN_IN)
                else -> auth.signInWithCredential(credential.toFirebaseCredential())
            }
        }
        verifyUser(auth.currentUser).toAccount()
    }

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
    }

    override suspend fun sendVerificationEmail(expectedAccountId: String): Result<Unit> = firebaseAuthResult {
        val user = requirePersonalUser()
        check(user.uid == expectedAccountId) { "The signed-in account changed before verification." }
        user.sendEmailVerification()
        check(verifyUser(user).uid == user.uid) { "The signed-in account changed during verification." }
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = firebaseAuthResult {
        auth.sendPasswordResetEmail(email.trim())
    }

    override suspend fun signOut(expectedAccountId: String): Result<Unit> = firebaseAuthResult {
        check(requirePersonalUser().uid == expectedAccountId) { "The signed-in account changed before sign-out." }
        PersonalPushRegistration.unregister()
        auth.signOut()
        check(auth.currentUser == null) { "The signed-in account changed during sign-out." }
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
)
