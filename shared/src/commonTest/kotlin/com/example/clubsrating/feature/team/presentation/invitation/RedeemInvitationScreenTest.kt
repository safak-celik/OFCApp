package com.example.clubsrating.feature.team.presentation.invitation

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RedeemInvitationScreenTest {
    @Test
    fun anyTypedCodeCanBeSubmittedSoTheFormatErrorIsExplained() {
        assertFalse(RedeemInvitationViewState().canSubmit)
        assertFalse(RedeemInvitationViewState(code = "   ").canSubmit)
        assertTrue(RedeemInvitationViewState(code = "ABC").canSubmit)
        assertFalse(RedeemInvitationViewState(code = "ABCDE-23456", isBusy = true).canSubmit)
    }
}
