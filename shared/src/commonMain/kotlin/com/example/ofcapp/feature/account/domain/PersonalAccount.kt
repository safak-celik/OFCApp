package com.example.ofcapp.feature.account.domain

data class PersonalAccount(val id: String, val email: String?, val isEmailVerified: Boolean)

enum class SignInProvider { GOOGLE, APPLE }

sealed interface ProviderCredential {
    val provider: SignInProvider

    /** The iOS SDK additionally requires the access token; Android only needs the ID token. */
    class Google(val idToken: String, val accessToken: String? = null) : ProviderCredential {
        override val provider: SignInProvider get() = SignInProvider.GOOGLE

        override fun toString(): String = "Google([redacted])"
    }

    /** [authorizationCode] allows revoking the Apple token when the account is deleted. */
    class Apple(val identityToken: String, val rawNonce: String, val authorizationCode: String? = null) : ProviderCredential {
        override val provider: SignInProvider get() = SignInProvider.APPLE

        override fun toString(): String = "Apple([redacted])"
    }

    /** The provider flow is run by the Firebase SDK itself (Android: Sign in with Apple web flow). */
    data class FirebaseWebFlow(override val provider: SignInProvider) : ProviderCredential
}

/** App rule for new email/password accounts (Firebase itself only requires 6 characters). */
object PasswordPolicy {
    const val MIN_LENGTH = 8
}

/** An account with this email already exists with another sign-in method. Nothing was linked. */
class AccountCollisionException(val email: String?) : Exception("An account with this email already exists.")

/** The provider identity already belongs to a different account and cannot be linked. */
class CredentialInUseException : Exception("This sign-in method already belongs to another account.")

/** The user dismissed a provider flow run by the Firebase SDK. */
class ProviderFlowCancelledException : Exception("The provider flow was cancelled.")

/**
 * Email/password did not match an account. Deliberately does not say which part was wrong,
 * so the app never reveals whether an account exists for an email.
 */
class InvalidCredentialsException : Exception("The email or password is wrong.")

/** The email address was rejected by the account service. */
class InvalidEmailException : Exception("The email address is invalid.")

/** The password was rejected by the account service as too weak. */
class WeakPasswordException : Exception("The password is too weak.")

/** The account service temporarily blocks further attempts. */
class TooManyAttemptsException : Exception("Too many attempts.")

/** The account service could not be reached. The operation may or may not have been applied. */
class AccountNetworkException : Exception("The account service could not be reached.")
