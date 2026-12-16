package com.example.clubsrating.feature.account.domain.usecase

import com.example.clubsrating.feature.account.domain.AccountCollisionException
import com.example.clubsrating.feature.account.domain.AccountNetworkException
import com.example.clubsrating.feature.account.domain.InvalidEmailException
import com.example.clubsrating.feature.account.domain.TooManyAttemptsException
import com.example.clubsrating.feature.account.domain.WeakPasswordException
import com.example.clubsrating.feature.account.presentation.FakePersonalAccountRepository
import com.example.clubsrating.feature.account.presentation.unverifiedAccount
import com.example.clubsrating.feature.account.presentation.verifiedAccount
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class RegisterWithPasswordUseCaseTest {
    private val repository = FakePersonalAccountRepository()
    private val registerWithPassword = RegisterWithPasswordUseCase(repository)

    @Test
    fun aNewAccountGetsItsConfirmationLink() = runTest {
        val outcome = assertIs<RegistrationOutcome.Created>(registerWithPassword(EMAIL, PASSWORD))

        assertEquals(unverifiedAccount, outcome.account)
        assertTrue(outcome.verificationMail?.isSuccess == true)
        assertEquals(listOf("register", "verification"), repository.calls)
    }

    @Test
    fun aFailedConfirmationMailDoesNotUndoTheRegistration() = runTest {
        val failure = AccountNetworkException()
        repository.verificationResult = Result.failure(failure)

        val outcome = assertIs<RegistrationOutcome.Created>(registerWithPassword(EMAIL, PASSWORD))

        assertEquals(unverifiedAccount, outcome.account)
        assertSame(failure, outcome.verificationMail?.exceptionOrNull())
    }

    @Test
    fun anAlreadyConfirmedAddressNeedsNoMail() = runTest {
        repository.registerResult = Result.success(verifiedAccount)

        val outcome = assertIs<RegistrationOutcome.Created>(registerWithPassword(EMAIL, PASSWORD))

        assertNull(outcome.verificationMail)
        assertEquals(listOf("register"), repository.calls)
    }

    @Test
    fun anExistingEmailIsReportedAndNothingElseIsTried() = runTest {
        repository.registerResult = Result.failure(AccountCollisionException(EMAIL))

        assertEquals(RegistrationOutcome.EmailInUse, registerWithPassword(EMAIL, PASSWORD))
        assertEquals(listOf("register"), repository.calls)
    }

    @Test
    fun inputTheServerRefusesIsRejectedWithoutLookingForAnAccount() = runTest {
        for (error in listOf(InvalidEmailException(), WeakPasswordException(), TooManyAttemptsException())) {
            repository.registerResult = Result.failure(error)
            val outcome = assertIs<RegistrationOutcome.Rejected>(registerWithPassword(EMAIL, PASSWORD))
            assertSame(error, outcome.cause)
        }
        assertEquals(List(3) { "register" }, repository.calls)
    }

    @Test
    fun anAccountCreatedDespiteALostConnectionIsFound() = runTest {
        repository.registerResult = Result.failure(AccountNetworkException())
        repository.accountAfterFailedRegistration = unverifiedAccount

        val outcome = assertIs<RegistrationOutcome.Recovered>(registerWithPassword(EMAIL, PASSWORD))

        assertIs<RegistrationRecovery.AwaitingVerification>(outcome.recovery)
    }

    @Test
    fun aFailedRegistrationThatCreatedNothingIsRecognised() = runTest {
        repository.registerResult = Result.failure(AccountNetworkException())

        val outcome = assertIs<RegistrationOutcome.Recovered>(registerWithPassword(EMAIL, PASSWORD))

        assertEquals(RegistrationRecovery.NotCreated, outcome.recovery)
    }

    @Test
    fun anUnreadableSessionLeavesTheResultOpen() = runTest {
        repository.registerResult = Result.failure(AccountNetworkException())
        repository.currentFailure = AccountNetworkException()

        assertEquals(RegistrationOutcome.Unconfirmed, registerWithPassword(EMAIL, PASSWORD))
    }

    @Test
    fun theSessionIsComparedWithTheRegisteredAddress() {
        assertEquals(RegistrationRecovery.NotCreated, classifyRegistrationRecovery(EMAIL, null))
        assertIs<RegistrationRecovery.OtherAccount>(classifyRegistrationRecovery("other@example.com", unverifiedAccount))
        assertIs<RegistrationRecovery.Verified>(classifyRegistrationRecovery(EMAIL, verifiedAccount))
        assertIs<RegistrationRecovery.AwaitingVerification>(classifyRegistrationRecovery(EMAIL.uppercase(), unverifiedAccount))
    }

    private companion object {
        const val EMAIL = "alex@example.com"
        const val PASSWORD = "secret123"
    }
}
