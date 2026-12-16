package com.example.clubsrating.feature.account.domain.usecase

import com.example.clubsrating.feature.account.domain.AccountCollisionException
import com.example.clubsrating.feature.account.domain.PersonalAccount
import com.example.clubsrating.feature.account.domain.PersonalAccountRepository
import com.example.clubsrating.feature.account.domain.ProviderCredential
import com.example.clubsrating.feature.account.domain.ProviderFlowCancelledException
import com.example.clubsrating.feature.account.domain.SignInProvider

/** What signing in with Google or Apple led to. The screen decides how to word and show it. */
sealed interface ProviderSignInOutcome {
    class SignedIn(val account: PersonalAccount) : ProviderSignInOutcome {
        override fun toString(): String = "SignedIn"
    }

    /** The user dismissed the provider's own flow; nothing happened and nothing is worth reporting. */
    data object Cancelled : ProviderSignInOutcome

    /**
     * The email already belongs to an account with another sign-in method. Nothing was linked: the user first signs
     * in the existing way and confirms, then [provider] can be linked (see the repository's `linkProvider`).
     */
    class ExistingAccountFound(val provider: SignInProvider, val email: String?) : ProviderSignInOutcome {
        override fun toString(): String = "ExistingAccountFound(provider=$provider)"
    }

    class Failed(val cause: Throwable) : ProviderSignInOutcome
}

/**
 * Signs in with the credential of a provider. A matching email is never linked on its own: it is reported as
 * [ProviderSignInOutcome.ExistingAccountFound] so the user has to prove the existing account first.
 */
class SignInWithProviderUseCase(private val repository: PersonalAccountRepository) {
    suspend operator fun invoke(credential: ProviderCredential): ProviderSignInOutcome = repository.signInWithProvider(credential).fold(
        onSuccess = { ProviderSignInOutcome.SignedIn(it) },
        onFailure = { error ->
            when (error) {
                is ProviderFlowCancelledException -> ProviderSignInOutcome.Cancelled
                is AccountCollisionException -> ProviderSignInOutcome.ExistingAccountFound(credential.provider, error.email)
                else -> ProviderSignInOutcome.Failed(error)
            }
        },
    )
}
