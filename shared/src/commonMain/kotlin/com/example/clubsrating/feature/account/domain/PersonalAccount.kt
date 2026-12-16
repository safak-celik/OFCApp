package com.example.clubsrating.feature.account.domain

/** [hasPassword]: the account can sign in with email and password (only then the email address can be changed). */
data class PersonalAccount(val id: String, val email: String?, val isEmailVerified: Boolean, val hasPassword: Boolean = false)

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

/** Minimum length for new passwords; the same rule is enforced by the Firebase project's password policy. */
object PasswordPolicy {
    const val MIN_LENGTH = 8

    /**
     * Advisory only: what the user sees while typing. It never blocks a registration, the minimum length above is
     * the only rule (length matters more than character mixes). Long phrases and mixed characters score higher,
     * very common passwords and one-character repeats always count as weak.
     */
    fun strengthOf(password: String): PasswordStrength {
        if (password.length < MIN_LENGTH) return PasswordStrength.WEAK
        if (password.lowercase() in COMMON_PASSWORDS || password.toSet().size <= 2) return PasswordStrength.WEAK
        val characterClasses = listOf<(Char) -> Boolean>(
            { it.isLowerCase() },
            { it.isUpperCase() },
            { it.isDigit() },
            { !it.isLetterOrDigit() },
        ).count { matches -> password.any(matches) }
        val score = (if (password.length >= LONG_LENGTH) 1 else 0) +
            (if (password.length >= VERY_LONG_LENGTH) 1 else 0) +
            (if (characterClasses >= 3) 1 else 0)
        return if (score >= 2) PasswordStrength.STRONG else PasswordStrength.FAIR
    }

    private const val LONG_LENGTH = 12
    private const val VERY_LONG_LENGTH = 16
    private val COMMON_PASSWORDS = setOf(
        "password", "password1", "passwort", "passwort1", "12345678", "123456789", "1234567890", "qwertz123", "qwerty123",
        "qwertyui", "11111111", "iloveyou", "abcd1234", "fifa2024", "fifa2025",
    )
}

enum class PasswordStrength { WEAK, FAIR, STRONG }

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

/**
 * The stored sign-in is no longer valid: the account was deleted or disabled (e.g. on another device) or its
 * session was revoked after a security-relevant change such as a new email address. The user has to sign in again.
 */
class AccountSessionInvalidException : Exception("The stored sign-in is no longer valid.")
