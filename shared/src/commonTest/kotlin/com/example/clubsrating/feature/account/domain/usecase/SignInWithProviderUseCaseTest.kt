package com.example.clubsrating.feature.account.domain.usecase

import com.example.clubsrating.feature.account.domain.AccountCollisionException
import com.example.clubsrating.feature.account.domain.AccountNetworkException
import com.example.clubsrating.feature.account.domain.ProviderCredential
import com.example.clubsrating.feature.account.domain.ProviderFlowCancelledException
import com.example.clubsrating.feature.account.domain.SignInProvider
import com.example.clubsrating.feature.account.presentation.FakePersonalAccountRepository
import com.example.clubsrating.feature.account.presentation.googleCredential
import com.example.clubsrating.feature.account.presentation.verifiedAccount
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame

class SignInWithProviderUseCaseTest {
    private val repository = FakePersonalAccountRepository()
    private val signInWithProvider = SignInWithProviderUseCase(repository)

    @Test
    fun aKnownProviderAccountIsSignedIn() = runTest {
        val outcome = assertIs<ProviderSignInOutcome.SignedIn>(signInWithProvider(googleCredential))

        assertEquals(verifiedAccount, outcome.account)
        assertEquals(listOf("provider:GOOGLE"), repository.calls)
    }

    @Test
    fun anExistingAccountWithTheSameEmailIsNeverLinkedOnItsOwn() = runTest {
        repository.providerResult = Result.failure(AccountCollisionException("alex@example.com"))

        val outcome = assertIs<ProviderSignInOutcome.ExistingAccountFound>(signInWithProvider(googleCredential))

        assertEquals(SignInProvider.GOOGLE, outcome.provider)
        assertEquals("alex@example.com", outcome.email)
        // Only the sign-in was tried: linking needs the user to prove the existing account first.
        assertEquals(listOf("provider:GOOGLE"), repository.calls)
    }

    @Test
    fun theCollisionKeepsTheProviderThatWasUsed() = runTest {
        repository.providerResult = Result.failure(AccountCollisionException(null))
        val apple = ProviderCredential.FirebaseWebFlow(SignInProvider.APPLE)

        val outcome = assertIs<ProviderSignInOutcome.ExistingAccountFound>(signInWithProvider(apple))

        assertEquals(SignInProvider.APPLE, outcome.provider)
        assertNull(outcome.email)
    }

    @Test
    fun aDismissedProviderFlowIsNotAnError() = runTest {
        repository.providerResult = Result.failure(ProviderFlowCancelledException())

        assertEquals(ProviderSignInOutcome.Cancelled, signInWithProvider(googleCredential))
    }

    @Test
    fun otherFailuresAreHandedOn() = runTest {
        val failure = AccountNetworkException()
        repository.providerResult = Result.failure(failure)

        val outcome = assertIs<ProviderSignInOutcome.Failed>(signInWithProvider(googleCredential))

        assertSame(failure, outcome.cause)
    }
}
