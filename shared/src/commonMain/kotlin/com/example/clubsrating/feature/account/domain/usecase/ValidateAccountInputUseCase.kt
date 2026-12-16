package com.example.clubsrating.feature.account.domain.usecase

import com.example.clubsrating.feature.account.domain.PasswordPolicy

/** What is wrong with the input of an account form. The screen words it and shows it at the field it concerns. */
enum class AccountInputProblem {
    INVALID_EMAIL,
    MISSING_PASSWORD,
    PASSWORD_TOO_SHORT,
    PASSWORD_MISMATCH,
    EMAIL_UNCHANGED,
}

/**
 * The rules for what may be sent to the server at all, one function per form; null means the input is fine. Cheap
 * checks only: the server still decides whether an address or password is accepted. The first problem in form order
 * is reported, so the user fixes one thing at a time.
 */
class ValidateAccountInputUseCase {
    fun forSignIn(
        email: String,
        password: String,
    ): AccountInputProblem? = emailProblem(email) ?: passwordPresenceProblem(password)

    fun forRegistration(
        email: String,
        password: String,
        confirmation: String,
    ): AccountInputProblem? {
        emailProblem(email)?.let { return it }
        passwordPresenceProblem(password)?.let { return it }
        if (password.length < PasswordPolicy.MIN_LENGTH) return AccountInputProblem.PASSWORD_TOO_SHORT
        if (confirmation != password) return AccountInputProblem.PASSWORD_MISMATCH
        return null
    }

    fun forPasswordReset(email: String): AccountInputProblem? = emailProblem(email)

    /** [currentEmail] is the address of the signed-in account; [password] confirms the request. */
    fun forEmailChange(
        newEmail: String,
        currentEmail: String,
        password: String,
    ): AccountInputProblem? {
        emailProblem(newEmail)?.let { return it }
        if (newEmail.trim().equals(currentEmail.trim(), ignoreCase = true)) return AccountInputProblem.EMAIL_UNCHANGED
        return passwordPresenceProblem(password)
    }

    private fun emailProblem(email: String): AccountInputProblem? {
        val trimmed = email.trim()
        return if (trimmed.isBlank() || '@' !in trimmed) AccountInputProblem.INVALID_EMAIL else null
    }

    private fun passwordPresenceProblem(password: String): AccountInputProblem? =
        if (password.isEmpty()) AccountInputProblem.MISSING_PASSWORD else null
}
