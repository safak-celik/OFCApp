package com.example.clubsrating.feature.account.domain.usecase

import com.example.clubsrating.feature.account.domain.AccountCollisionException
import com.example.clubsrating.feature.account.domain.InvalidEmailException
import com.example.clubsrating.feature.account.domain.PersonalAccount
import com.example.clubsrating.feature.account.domain.PersonalAccountRepository
import com.example.clubsrating.feature.account.domain.TooManyAttemptsException
import com.example.clubsrating.feature.account.domain.WeakPasswordException

/** What registering with email and password led to. The screen decides how to word and show it. */
sealed interface RegistrationOutcome {
    /**
     * The account exists. [verificationMail] is the result of sending the confirmation link; null when the
     * address needed no confirmation.
     */
    class Created(val account: PersonalAccount, val verificationMail: Result<Unit>?) : RegistrationOutcome {
        override fun toString(): String = "Created(verificationMail=$verificationMail)"
    }

    /** The email already has an account (maybe with another sign-in method); nothing was created. */
    data object EmailInUse : RegistrationOutcome

    /** Rejected before anything was created (invalid email, weak password, too many attempts). */
    class Rejected(val cause: Throwable) : RegistrationOutcome

    /** The request failed, but it may still have created the account: this is what the session shows now. */
    class Recovered(val recovery: RegistrationRecovery) : RegistrationOutcome

    /** The request failed and the session could not be read either, so nobody knows whether the account exists. */
    data object Unconfirmed : RegistrationOutcome
}

/** Where a registration stands after a request failed (e.g. the connection dropped after the account was created). */
sealed interface RegistrationRecovery {
    /** Nothing was created. */
    data object NotCreated : RegistrationRecovery

    /** Someone else is signed in on this device; the registered address does not belong to that account. */
    class OtherAccount(val account: PersonalAccount) : RegistrationRecovery

    /** The account was created and its address is already confirmed. */
    class Verified(val account: PersonalAccount) : RegistrationRecovery

    /** The account was created and still waits for the confirmation link. */
    class AwaitingVerification(val account: PersonalAccount) : RegistrationRecovery
}

/** Compares the account the session shows with the address that was being registered. */
fun classifyRegistrationRecovery(
    email: String,
    account: PersonalAccount?,
): RegistrationRecovery = when {
    account == null -> RegistrationRecovery.NotCreated
    !account.email.equals(email, ignoreCase = true) -> RegistrationRecovery.OtherAccount(account)
    account.isEmailVerified -> RegistrationRecovery.Verified(account)
    else -> RegistrationRecovery.AwaitingVerification(account)
}

/**
 * Creates the account, sends the confirmation link and, if the request fails in an unclear way, finds out whether
 * the account exists after all. Does not validate the input and does not know about screens or analytics.
 */
class RegisterWithPasswordUseCase(private val repository: PersonalAccountRepository) {
    suspend operator fun invoke(
        email: String,
        password: String,
    ): RegistrationOutcome = repository.register(email, password).fold(
        onSuccess = { account ->
            RegistrationOutcome.Created(
                account = account,
                verificationMail = if (account.isEmailVerified) null else repository.sendVerificationEmail(account.id),
            )
        },
        onFailure = { error ->
            when (error) {
                is AccountCollisionException -> RegistrationOutcome.EmailInUse
                is InvalidEmailException, is WeakPasswordException, is TooManyAttemptsException -> RegistrationOutcome.Rejected(error)
                // The account may have been created despite the error (e.g. connection lost).
                else -> recover(email)
            }
        },
    )

    private suspend fun recover(email: String): RegistrationOutcome = repository.currentAccount(refresh = false).fold(
        onSuccess = { account -> RegistrationOutcome.Recovered(classifyRegistrationRecovery(email, account)) },
        onFailure = { RegistrationOutcome.Unconfirmed },
    )
}
