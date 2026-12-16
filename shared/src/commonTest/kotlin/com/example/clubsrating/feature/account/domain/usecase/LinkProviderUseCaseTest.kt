package com.example.clubsrating.feature.account.domain.usecase

import com.example.clubsrating.feature.account.domain.AccountNetworkException
import com.example.clubsrating.feature.account.domain.CredentialInUseException
import com.example.clubsrating.feature.account.domain.ProviderFlowCancelledException
import com.example.clubsrating.feature.account.presentation.FakePersonalAccountRepository
import com.example.clubsrating.feature.account.presentation.googleCredential
import com.example.clubsrating.feature.account.presentation.verifiedAccount
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

class LinkProviderUseCaseTest {
    private val repository = FakePersonalAccountRepository()
    private val linkProvider = LinkProviderUseCase(repository)

    @Test
    fun theProviderIsAddedToTheAccount() = runTest {
        val outcome = assertIs<LinkProviderOutcome.Linked>(linkProvider("uid-1", googleCredential))

        assertEquals(verifiedAccount, outcome.account)
        assertEquals(listOf("link:GOOGLE"), repository.calls)
    }

    @Test
    fun anIdentityOfAnotherAccountCannotBeAdded() = runTest {
        repository.linkResult = Result.failure(CredentialInUseException())

        assertEquals(LinkProviderOutcome.CredentialInUse, linkProvider("uid-1", googleCredential))
    }

    @Test
    fun aDismissedProviderFlowIsNotAnError() = runTest {
        repository.linkResult = Result.failure(ProviderFlowCancelledException())

        assertEquals(LinkProviderOutcome.Cancelled, linkProvider("uid-1", googleCredential))
    }

    @Test
    fun otherFailuresAreHandedOn() = runTest {
        val failure = AccountNetworkException()
        repository.linkResult = Result.failure(failure)

        val outcome = assertIs<LinkProviderOutcome.Failed>(linkProvider("uid-1", googleCredential))

        assertSame(failure, outcome.cause)
    }
}
