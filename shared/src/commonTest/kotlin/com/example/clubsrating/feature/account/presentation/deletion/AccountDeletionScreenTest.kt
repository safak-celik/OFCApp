package com.example.clubsrating.feature.account.presentation.deletion

import com.example.clubsrating.feature.account.domain.AccountDeletionPreview
import com.example.clubsrating.feature.account.domain.ReauthMethod
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AccountDeletionScreenTest {
    private val reviewed = AccountDeletionViewState(
        preview = AccountDeletionPreview(emptyList(), membershipCount = 1),
        methods = listOf(ReauthMethod.PASSWORD, ReauthMethod.GOOGLE),
        isBusy = false,
    )

    @Test
    fun continuingNeedsTheConfirmationWordIgnoringCaseAndSpaces() {
        assertFalse(reviewed.canContinue("LÖSCHEN"))
        assertTrue(reviewed.copy(confirmText = "  löschen ").canContinue("LÖSCHEN"))
        assertFalse(reviewed.copy(confirmText = "löschen bitte").canContinue("LÖSCHEN"))
    }

    @Test
    fun continuingNeedsALoadedReviewAndNoRunningRequest() {
        assertFalse(reviewed.copy(confirmText = "LÖSCHEN", preview = null).canContinue("LÖSCHEN"))
        assertFalse(reviewed.copy(confirmText = "LÖSCHEN", isBusy = true).canContinue("LÖSCHEN"))
    }

    @Test
    fun passwordConfirmationIsOfferedForPasswordAccountsAndNeedsInput() {
        assertTrue(reviewed.offersPassword)
        assertFalse(reviewed.canDeleteWithPassword)
        assertTrue(reviewed.copy(password = "secret").canDeleteWithPassword)
        assertFalse(reviewed.copy(password = "secret", isBusy = true).canDeleteWithPassword)
        assertFalse(reviewed.copy(methods = listOf(ReauthMethod.APPLE)).offersPassword)
    }

    @Test
    fun providersAreOfferedWhenTheAccountUsesThemAndThePlatformSupportsThem() {
        assertTrue(reviewed.offersProvider(ReauthMethod.GOOGLE, isPlatformAvailable = true))
        assertFalse(reviewed.offersProvider(ReauthMethod.GOOGLE, isPlatformAvailable = false))
        assertFalse(reviewed.offersProvider(ReauthMethod.APPLE, isPlatformAvailable = true))
        assertFalse(reviewed.offersProvider(ReauthMethod.PASSWORD, isPlatformAvailable = true))
    }
}
