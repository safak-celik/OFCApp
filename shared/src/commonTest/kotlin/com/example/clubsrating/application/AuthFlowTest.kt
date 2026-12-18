package com.example.clubsrating.application

import androidx.compose.runtime.saveable.SaverScope
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AuthFlowTest {
    @Test
    fun registeringATeamStartsWithTheAccountAndContinuesWithTheClub() {
        val flow = AuthFlow()
        flow.chooseRegisterTeam()
        assertEquals(AuthEntryScreen.ACCOUNT, flow.screen)
        assertTrue(flow.prefersRegistration)
        assertEquals(AuthJourney.registerAccount, flow.journeyStep)

        assertNull(flow.onAccountVerified())
        assertEquals(AuthEntryScreen.TEAM_REGISTRATION, flow.screen)
        assertEquals(AuthJourney.registerClub, flow.journeyStep)

        flow.onTeamRegistered()
        assertEquals(AuthEntryScreen.TEAM_HUB, flow.screen)
        assertNull(flow.intent)
        assertNull(flow.journeyStep)
    }

    @Test
    fun invitationCodeWaitsForTheAccountAndIsRedeemedAfterwards() {
        val flow = AuthFlow()
        flow.chooseJoinWithCode()
        assertEquals(AuthEntryScreen.REDEEM_INVITATION, flow.screen)
        assertEquals(AuthJourney.joinCode, flow.journeyStep)

        flow.requireAccountForInvitation("ABCDE23456")
        assertEquals(AuthEntryScreen.ACCOUNT, flow.screen)
        assertEquals(AuthJourney.joinAccount, flow.journeyStep)

        assertEquals("ABCDE23456", flow.onAccountVerified())
        assertEquals(AuthEntryScreen.REDEEM_INVITATION, flow.screen)
        assertNull(flow.intent)

        flow.back()
        assertEquals(AuthEntryScreen.TEAM_HUB, flow.screen)
    }

    @Test
    fun theTeamOfThePendingInvitationIsKnownUntilTheAccountIsReady() {
        val flow = AuthFlow()
        flow.chooseJoinWithCode()
        flow.requireAccountForInvitation("ABCDE23456", "Pro Clubs United")
        assertEquals("Pro Clubs United", flow.invitationTeamName)

        flow.back()
        assertNull(flow.invitationTeamName)

        flow.requireAccountForInvitation("ABCDE23456", "Pro Clubs United")
        flow.onAccountVerified()
        assertNull(flow.invitationTeamName)
    }

    @Test
    fun backFromTheAccountStepOfAnInvitationReturnsToTheCode() {
        val flow = AuthFlow()
        flow.chooseJoinWithCode()
        flow.requireAccountForInvitation("ABCDE23456")
        flow.back()
        assertEquals(AuthEntryScreen.REDEEM_INVITATION, flow.screen)

        flow.back()
        assertEquals(AuthEntryScreen.WELCOME, flow.screen)
        assertNull(flow.intent)

        // The code entered before was dropped: a later sign-in no longer redeems it.
        flow.chooseSignIn()
        assertNull(flow.onAccountVerified())
    }

    @Test
    fun signingInOpensTheTeamsAndRevisitingTheAccountDoesNotJump() {
        val flow = AuthFlow()
        flow.chooseSignIn()
        assertFalse(flow.prefersRegistration)
        assertNull(flow.journeyStep)
        flow.onAccountVerified()
        assertEquals(AuthEntryScreen.TEAM_HUB, flow.screen)

        flow.openAccount()
        assertEquals(AuthEntryScreen.ACCOUNT, flow.screen)
        flow.onAccountVerified()
        assertEquals(AuthEntryScreen.ACCOUNT, flow.screen)
    }

    @Test
    fun theTeamOverviewIsTheRootOfASignedInAccount() {
        val flow = AuthFlow()
        flow.chooseSignIn()
        flow.onAccountVerified()
        assertEquals(AuthEntryScreen.TEAM_HUB, flow.screen)

        // No step back into the account form: the overview is the home screen.
        flow.back()
        assertEquals(AuthEntryScreen.TEAM_HUB, flow.screen)

        // The account is reached from the top bar and leads back to the overview.
        flow.openAccount()
        flow.onAccountSignedIn(true)
        flow.back()
        assertEquals(AuthEntryScreen.TEAM_HUB, flow.screen)
    }

    @Test
    fun backFromTheAccountFormAfterSigningOutStillLeadsToTheWelcomeScreen() {
        val flow = AuthFlow()
        flow.openTeams()
        flow.openAccount()
        flow.onAccountSignedIn(true)
        flow.onAccountSignedIn(false)
        flow.back()
        assertEquals(AuthEntryScreen.WELCOME, flow.screen)
    }

    @Test
    fun storedAccountsSkipTheWelcomeScreen() {
        val unverified = AuthFlow().apply { onStoredAccount(isVerified = false) }
        assertEquals(AuthEntryScreen.ACCOUNT, unverified.screen)

        val verified = AuthFlow().apply { onStoredAccount(isVerified = true) }
        assertEquals(AuthEntryScreen.TEAM_HUB, verified.screen)

        val inDetails = AuthFlow().apply {
            openTeamDetails(AuthFlowTeam("pt_common-gen5_111", "Pro Clubs United"))
            onStoredAccount(isVerified = true)
        }
        assertEquals(AuthEntryScreen.TEAM_DETAILS, inDetails.screen)
    }

    @Test
    fun teamManagementScreensStepBackOneLevel() {
        val flow = AuthFlow()
        flow.openTeams()
        flow.openTeamDetails(AuthFlowTeam("pt_common-gen5_111", "Pro Clubs United"))
        flow.openInvitations()
        flow.back()
        assertEquals(AuthEntryScreen.TEAM_DETAILS, flow.screen)
        flow.back()
        assertEquals(AuthEntryScreen.TEAM_HUB, flow.screen)
        flow.back()
        assertEquals(AuthEntryScreen.TEAM_HUB, flow.screen)
    }

    @Test
    fun deletedAccountStartsOverOnTheWelcomeScreen() {
        val flow = AuthFlow()
        flow.chooseJoinWithCode()
        flow.requireAccountForInvitation("ABCDE23456")
        flow.openAccountDeletion()
        flow.onAccountDeleted()

        assertEquals(AuthEntryScreen.WELCOME, flow.screen)
        assertNull(flow.intent)
        assertNull(flow.onAccountVerified())
    }

    @Test
    fun signingOutFromTheSettingsStartsOverOnTheWelcomeScreen() {
        val flow = AuthFlow()
        flow.onStoredAccount(isVerified = true)
        flow.requestAccountScreen()
        flow.onSignedOut()

        assertEquals(AuthEntryScreen.WELCOME, flow.screen)
        flow.onStoredAccount(isVerified = true)
        assertEquals(AuthEntryScreen.TEAM_HUB, flow.screen)
    }

    @Test
    fun theAccountScreenRequestedFromTheSettingsOpensOnceInsteadOfTheTeamOverview() {
        val flow = AuthFlow()
        flow.requestAccountScreen()
        flow.onStoredAccount(isVerified = true)
        assertEquals(AuthEntryScreen.ACCOUNT, flow.screen)

        flow.openTeams()
        flow.onStoredAccount(isVerified = true)
        assertEquals(AuthEntryScreen.TEAM_HUB, flow.screen)
    }

    @Test
    fun joiningATeamFromTheSettingsOpensTheCodeEntryAndBackLeadsToTheTeamOverview() {
        val flow = AuthFlow()
        flow.openRedeemFromHub()
        flow.onStoredAccount(isVerified = true)
        assertEquals(AuthEntryScreen.REDEEM_INVITATION, flow.screen)

        flow.back()
        assertEquals(AuthEntryScreen.TEAM_HUB, flow.screen)
    }

    @Test
    fun invalidSessionReturnsToTheSignInAndIsExplainedOnce() {
        val flow = AuthFlow()
        flow.chooseJoinWithCode()
        flow.requireAccountForInvitation("ABCDE23456")
        flow.openTeams()
        flow.onSessionInvalid()

        assertEquals(AuthEntryScreen.ACCOUNT, flow.screen)
        assertNull(flow.intent)
        assertTrue(flow.isSessionInvalid)
        flow.onSessionInvalidShown()
        assertFalse(flow.isSessionInvalid)
        assertNull(flow.onAccountVerified(), "a code entered before the invalid session is not redeemed")
    }

    @Test
    fun stateSurvivesSavingAndRestoring() {
        val flow = AuthFlow()
        flow.chooseJoinWithCode()
        flow.requireAccountForInvitation("ABCDE23456", "Pro Clubs United")
        flow.openTeamDetails(AuthFlowTeam("pt_common-gen5_111", "Pro Clubs United"))

        val saved = assertNotNull(with(AuthFlow.Saver) { SaverScope { true }.save(flow) })
        val restored = assertNotNull(AuthFlow.Saver.restore(saved))

        assertEquals(flow.screen, restored.screen)
        assertEquals(flow.intent, restored.intent)
        assertEquals(flow.selectedTeam, restored.selectedTeam)
        assertEquals(flow.isSessionInvalid, restored.isSessionInvalid)
        assertEquals("Pro Clubs United", restored.invitationTeamName)
        assertEquals("ABCDE23456", restored.onAccountVerified())
    }
}
