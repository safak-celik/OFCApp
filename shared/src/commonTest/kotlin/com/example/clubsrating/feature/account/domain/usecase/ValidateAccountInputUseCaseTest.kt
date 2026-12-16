package com.example.clubsrating.feature.account.domain.usecase

import com.example.clubsrating.feature.account.domain.PasswordPolicy
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ValidateAccountInputUseCaseTest {
    private val validate = ValidateAccountInputUseCase()

    @Test
    fun signInNeedsAnAddressAndAPassword() {
        assertNull(validate.forSignIn("alex@example.com", "x"))
        assertEquals(AccountInputProblem.INVALID_EMAIL, validate.forSignIn("alex", "secret123"))
        assertEquals(AccountInputProblem.INVALID_EMAIL, validate.forSignIn("   ", "secret123"))
        assertEquals(AccountInputProblem.MISSING_PASSWORD, validate.forSignIn("alex@example.com", ""))
        // Signing in accepts any length: old accounts may predate the current minimum.
        assertNull(validate.forSignIn("alex@example.com", "a"))
    }

    @Test
    fun surroundingSpacesAroundTheAddressDoNotMatter() {
        assertNull(validate.forSignIn("  alex@example.com ", "secret123"))
        assertNull(validate.forPasswordReset(" alex@example.com "))
    }

    @Test
    fun theFirstProblemInFormOrderIsReported() {
        assertEquals(AccountInputProblem.INVALID_EMAIL, validate.forRegistration("alex", "", "other"))
        assertEquals(AccountInputProblem.MISSING_PASSWORD, validate.forRegistration("alex@example.com", "", "other"))
        assertEquals(AccountInputProblem.PASSWORD_TOO_SHORT, validate.forRegistration("alex@example.com", "short", "other"))
        assertEquals(AccountInputProblem.PASSWORD_MISMATCH, validate.forRegistration("alex@example.com", "secret123", "secret124"))
    }

    @Test
    fun registrationAcceptsAPasswordOfExactlyTheMinimumLength() {
        val password = "a".repeat(PasswordPolicy.MIN_LENGTH)
        assertNull(validate.forRegistration("alex@example.com", password, password))
        assertEquals(
            AccountInputProblem.PASSWORD_TOO_SHORT,
            validate.forRegistration("alex@example.com", password.dropLast(1), password.dropLast(1)),
        )
    }

    @Test
    fun aPasswordResetOnlyNeedsTheAddress() {
        assertNull(validate.forPasswordReset("alex@example.com"))
        assertEquals(AccountInputProblem.INVALID_EMAIL, validate.forPasswordReset("alex"))
    }

    @Test
    fun anEmailChangeNeedsANewAddressAndThePassword() {
        assertNull(validate.forEmailChange("new@example.com", "alex@example.com", "secret123"))
        assertEquals(AccountInputProblem.INVALID_EMAIL, validate.forEmailChange("new", "alex@example.com", "secret123"))
        assertEquals(AccountInputProblem.EMAIL_UNCHANGED, validate.forEmailChange("ALEX@example.com", "alex@example.com", "secret123"))
        assertEquals(AccountInputProblem.EMAIL_UNCHANGED, validate.forEmailChange(" alex@example.com ", "alex@example.com", "secret123"))
        assertEquals(AccountInputProblem.MISSING_PASSWORD, validate.forEmailChange("new@example.com", "alex@example.com", ""))
    }
}
