package com.example.clubsrating.feature.account.domain.usecase

import com.example.clubsrating.feature.account.domain.CredentialInUseException
import com.example.clubsrating.feature.account.domain.PersonalAccount
import com.example.clubsrating.feature.account.domain.PersonalAccountRepository
import com.example.clubsrating.feature.account.domain.ProviderCredential
import com.example.clubsrating.feature.account.domain.ProviderFlowCancelledException

/** What adding a sign-in method to the signed-in account led to. */
sealed interface LinkProviderOutcome {
    class Linked(val account: PersonalAccount) : LinkProviderOutcome {
        override fun toString(): String = "Linked"
    }

    /** The user dismissed the provider's own flow; nothing happened and nothing is worth reporting. */
    data object Cancelled : LinkProviderOutcome

    /** This Google or Apple identity already belongs to another account, so it cannot be added to this one. */
    data object CredentialInUse : LinkProviderOutcome

    class Failed(val cause: Throwable) : LinkProviderOutcome
}

/**
 * Adds a provider to the account the user has just signed in to, the second half of
 * [SignInWithProviderUseCase]'s "existing account found". Only call it after the user confirmed the link; the
 * repository checks that the signed-in account is still [accountId].
 */
class LinkProviderUseCase(private val repository: PersonalAccountRepository) {
    suspend operator fun invoke(
        accountId: String,
        credential: ProviderCredential,
    ): LinkProviderOutcome = repository.linkProvider(accountId, credential).fold(
        onSuccess = { LinkProviderOutcome.Linked(it) },
        onFailure = { error ->
            when (error) {
                is ProviderFlowCancelledException -> LinkProviderOutcome.Cancelled
                is CredentialInUseException -> LinkProviderOutcome.CredentialInUse
                else -> LinkProviderOutcome.Failed(error)
            }
        },
    )
}
