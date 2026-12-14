package com.example.ofcapp.feature.account.presentation

import com.example.ofcapp.analytics.AnalyticsScreen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PersonalAccountScreenTest {
    private fun state(mode: PersonalAccountMode) = PersonalAccountViewState(mode = mode)

    @Test
    fun emailIsAskedForInEveryFormThatNeedsTheAddress() {
        val withEmail = PersonalAccountMode.entries.filter { state(it).showsEmailField }
        assertEquals(listOf(PersonalAccountMode.SIGN_IN, PersonalAccountMode.REGISTER, PersonalAccountMode.RESET_PASSWORD), withEmail)
    }

    @Test
    fun passwordIsAskedForSignInRegistrationAndTheEmailCorrection() {
        val withPassword = PersonalAccountMode.entries.filter { state(it).showsPasswordField }
        assertEquals(
            listOf(
                PersonalAccountMode.SIGN_IN,
                PersonalAccountMode.REGISTER,
                PersonalAccountMode.CORRECT_EMAIL,
                PersonalAccountMode.CHANGE_EMAIL,
            ),
            withPassword,
        )
    }

    @Test
    fun newAddressFieldOnlyWhileChangingTheEmail() {
        assertEquals(listOf(PersonalAccountMode.CHANGE_EMAIL), PersonalAccountMode.entries.filter { state(it).showsNewEmailField })
    }

    @Test
    fun emailChangeIsOfferedToSignedInPasswordAccounts() {
        assertTrue(PersonalAccountViewState(mode = PersonalAccountMode.SIGNED_IN, canChangeEmail = true).canOfferEmailChange)
        assertFalse(PersonalAccountViewState(mode = PersonalAccountMode.SIGNED_IN, canChangeEmail = false).canOfferEmailChange)
        assertFalse(PersonalAccountViewState(mode = PersonalAccountMode.VERIFY_EMAIL, canChangeEmail = true).canOfferEmailChange)
    }

    @Test
    fun providerButtonsOnlyOnTheFormsAndOnlyIfAPlatformProviderExists() {
        assertTrue(state(PersonalAccountMode.SIGN_IN).showsProviderButtons(isGoogleAvailable = true, isAppleAvailable = false))
        assertTrue(state(PersonalAccountMode.REGISTER).showsProviderButtons(isGoogleAvailable = false, isAppleAvailable = true))
        assertFalse(state(PersonalAccountMode.SIGN_IN).showsProviderButtons(isGoogleAvailable = false, isAppleAvailable = false))
        assertFalse(state(PersonalAccountMode.RESET_PASSWORD).showsProviderButtons(isGoogleAvailable = true, isAppleAvailable = true))
        assertFalse(state(PersonalAccountMode.VERIFY_EMAIL).showsProviderButtons(isGoogleAvailable = true, isAppleAvailable = true))
    }

    @Test
    fun deletionIsOfferedForSignedInAccountsButNotDuringAnAccountConflict() {
        assertTrue(state(PersonalAccountMode.SIGNED_IN).canOfferAccountDeletion)
        assertTrue(state(PersonalAccountMode.VERIFY_EMAIL).canOfferAccountDeletion)
        assertFalse(state(PersonalAccountMode.SIGN_IN).canOfferAccountDeletion)
        assertFalse(PersonalAccountViewState(mode = PersonalAccountMode.VERIFY_EMAIL, accountConflict = true).canOfferAccountDeletion)
    }

    @Test
    fun everyVisibleStepIsTrackedAsItsOwnScreen() {
        assertNull(PersonalAccountMode.RESTORE.analyticsScreen)
        val screens = PersonalAccountMode.entries.mapNotNull { it.analyticsScreen }
        assertEquals(PersonalAccountMode.entries.size - 1, screens.toSet().size)
        assertEquals(AnalyticsScreen.ACCOUNT_SIGN_IN, PersonalAccountMode.SIGN_IN.analyticsScreen)
        assertEquals(AnalyticsScreen.ACCOUNT, PersonalAccountMode.SIGNED_IN.analyticsScreen)
    }
}
