package com.example.clubsrating.feature.account.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class PasswordPolicyTest {
    @Test
    fun tooShortPasswordsAreWeak() {
        assertEquals(PasswordStrength.WEAK, PasswordPolicy.strengthOf("Ab1!"))
        assertEquals(PasswordStrength.WEAK, PasswordPolicy.strengthOf("Abc123!"))
    }

    @Test
    fun commonPasswordsAndRepeatsAreWeakWhateverTheirLength() {
        assertEquals(PasswordStrength.WEAK, PasswordPolicy.strengthOf("Password"))
        assertEquals(PasswordStrength.WEAK, PasswordPolicy.strengthOf("12345678"))
        assertEquals(PasswordStrength.WEAK, PasswordPolicy.strengthOf("aaaaaaaaaaaaaaaa"))
        assertEquals(PasswordStrength.WEAK, PasswordPolicy.strengthOf("abababababab"))
    }

    @Test
    fun allowedPasswordsOfAverageQualityAreFair() {
        assertEquals(PasswordStrength.FAIR, PasswordPolicy.strengthOf("secret123"))
        assertEquals(PasswordStrength.FAIR, PasswordPolicy.strengthOf("Secret12!x"))
    }

    @Test
    fun longPhrasesAndLongMixedPasswordsAreStrong() {
        assertEquals(PasswordStrength.STRONG, PasswordPolicy.strengthOf("correct horse battery"))
        assertEquals(PasswordStrength.STRONG, PasswordPolicy.strengthOf("Summer2024!!"))
    }

    @Test
    fun aPasswordOfExactlyTheMinimumLengthIsNotWeakJustForBeingShort() {
        // Strength is advice only: the registration rule stays the minimum length.
        assertEquals(PasswordStrength.FAIR, PasswordPolicy.strengthOf("abcdefgh"))
    }
}
