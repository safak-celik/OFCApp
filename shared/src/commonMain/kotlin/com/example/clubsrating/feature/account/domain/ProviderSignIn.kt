package com.example.clubsrating.feature.account.domain

sealed interface ProviderResult {
    class Success(val credential: ProviderCredential) : ProviderResult {
        override fun toString(): String = "Success([redacted])"
    }

    data object Cancelled : ProviderResult
    data object Failure : ProviderResult
}

/** Native provider flow (Credential Manager, Sign in with Apple). Must not change the Firebase session itself. */
fun interface ProviderSignInLauncher {
    suspend fun signIn(): ProviderResult
}

/** Provided by the platform entry points; a missing launcher hides the provider button. */
data class ProviderSignInLaunchers(
    val google: ProviderSignInLauncher? = null,
    val apple: ProviderSignInLauncher? = null,
    val appleTokenRevoker: AppleTokenRevoker? = null,
)
