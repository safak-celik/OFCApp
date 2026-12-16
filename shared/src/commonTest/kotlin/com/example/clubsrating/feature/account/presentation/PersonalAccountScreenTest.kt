package com.example.clubsrating.feature.account.presentation

import com.example.clubsrating.analytics.AnalyticsScreen
import com.example.clubsrating.core.error.AppError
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

    @Test
    fun backOnTheFormTheUserCameForLeavesTheScreen() {
        assertNull(PersonalAccountMode.REGISTER.backTarget(entryMode = PersonalAccountMode.REGISTER))
        assertNull(PersonalAccountMode.SIGN_IN.backTarget(entryMode = PersonalAccountMode.SIGN_IN))
    }

    @Test
    fun backFromTheOtherFormReturnsToTheFormTheUserCameFor() {
        assertEquals(PersonalAccountMode.SIGN_IN, PersonalAccountMode.REGISTER.backTarget(entryMode = PersonalAccountMode.SIGN_IN))
        assertEquals(PersonalAccountMode.REGISTER, PersonalAccountMode.SIGN_IN.backTarget(entryMode = PersonalAccountMode.REGISTER))
    }

    @Test
    fun confirmationStepsGoBackToWhereTheyWereOpened() {
        assertEquals(PersonalAccountMode.SIGN_IN, PersonalAccountMode.RESET_PASSWORD.backTarget(PersonalAccountMode.REGISTER))
        assertEquals(PersonalAccountMode.VERIFY_EMAIL, PersonalAccountMode.CORRECT_EMAIL.backTarget(PersonalAccountMode.SIGN_IN))
        assertEquals(PersonalAccountMode.SIGNED_IN, PersonalAccountMode.CHANGE_EMAIL.backTarget(PersonalAccountMode.SIGN_IN))
        assertNull(PersonalAccountMode.VERIFY_EMAIL.backTarget(PersonalAccountMode.SIGN_IN))
        assertNull(PersonalAccountMode.SIGNED_IN.backTarget(PersonalAccountMode.SIGN_IN))
    }

    @Test
    fun formsGetTheCompactHeaderAndStatusStepsKeepTheIcon() {
        assertEquals(
            listOf(
                PersonalAccountMode.SIGN_IN,
                PersonalAccountMode.REGISTER,
                PersonalAccountMode.RESET_PASSWORD,
                PersonalAccountMode.CORRECT_EMAIL,
                PersonalAccountMode.CHANGE_EMAIL,
            ),
            PersonalAccountMode.entries.filter { it.isForm },
        )
    }

    @Test
    fun inputErrorsAreShownAtTheirField() {
        fun error(
            mode: PersonalAccountMode,
            message: PersonalAccountMessage,
        ) = PersonalAccountViewState(mode = mode, message = message, isError = true).errorField

        assertEquals(AccountField.EMAIL, error(PersonalAccountMode.SIGN_IN, PersonalAccountMessage.INVALID_EMAIL))
        assertEquals(AccountField.NEW_EMAIL, error(PersonalAccountMode.CHANGE_EMAIL, PersonalAccountMessage.INVALID_EMAIL))
        assertEquals(AccountField.NEW_EMAIL, error(PersonalAccountMode.CHANGE_EMAIL, PersonalAccountMessage.EMAIL_IN_USE))
        assertEquals(AccountField.PASSWORD, error(PersonalAccountMode.REGISTER, PersonalAccountMessage.PASSWORD_TOO_SHORT))
        assertEquals(AccountField.PASSWORD, error(PersonalAccountMode.CORRECT_EMAIL, PersonalAccountMessage.WRONG_PASSWORD))
    }

    @Test
    fun otherMessagesStayBelowTheForm() {
        assertNull(
            PersonalAccountViewState(
                mode = PersonalAccountMode.SIGN_IN,
                message = PersonalAccountMessage.INVALID_CREDENTIALS,
                isError = true,
            ).errorField,
        )
        assertNull(PersonalAccountViewState(mode = PersonalAccountMode.SIGN_IN, message = PersonalAccountMessage.NETWORK, isError = true).errorField)
        assertNull(
            PersonalAccountViewState(
                mode = PersonalAccountMode.RESET_PASSWORD,
                message = PersonalAccountMessage.RESET_SENT,
                isError = false,
            ).errorField,
        )
        // The password field is hidden while resetting, so a password message cannot point to it.
        assertNull(
            PersonalAccountViewState(
                mode = PersonalAccountMode.RESET_PASSWORD,
                message = PersonalAccountMessage.MISSING_PASSWORD,
                isError = true,
            ).errorField,
        )
    }

    @Test
    fun onlyFailuresThatAreNotAboutTheInputGoToTheErrorSheet() {
        fun sheetErrorFor(message: PersonalAccountMessage) = PersonalAccountViewState(message = message, isError = true).sheetError

        assertEquals(AppError.NO_INTERNET, sheetErrorFor(PersonalAccountMessage.NETWORK)?.error)
        assertEquals(AppError.UNKNOWN, sheetErrorFor(PersonalAccountMessage.ERROR)?.error)
        assertNull(sheetErrorFor(PersonalAccountMessage.INVALID_CREDENTIALS))
        assertNull(sheetErrorFor(PersonalAccountMessage.WRONG_PASSWORD))
        assertNull(sheetErrorFor(PersonalAccountMessage.ACCOUNT_EXISTS))
        assertNull(PersonalAccountViewState(message = PersonalAccountMessage.RESET_SENT).sheetError)
    }
}
