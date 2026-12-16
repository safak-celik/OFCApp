package com.example.clubsrating.application

import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.account_reset_title
import clubsrating.composeapp.generated.resources.account_verify_title
import clubsrating.composeapp.generated.resources.auth_title_account
import clubsrating.composeapp.generated.resources.auth_title_join
import clubsrating.composeapp.generated.resources.team_redeem_title
import clubsrating.composeapp.generated.resources.team_reg_title
import com.example.clubsrating.feature.account.presentation.PersonalAccountMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AuthEntryTest {
    @Test
    fun welcomeHasNoTopBarTitle() {
        assertNull(authEntryTitle(AuthEntryScreen.WELCOME, null))
    }

    @Test
    fun accountTitleNamesTheChosenJourney() {
        // The sign-in form carries its own headline.
        assertNull(authEntryTitle(AuthEntryScreen.ACCOUNT, AuthIntent.SIGN_IN))
        assertEquals(Res.string.team_reg_title, authEntryTitle(AuthEntryScreen.ACCOUNT, AuthIntent.REGISTER_TEAM))
        assertEquals(Res.string.auth_title_join, authEntryTitle(AuthEntryScreen.ACCOUNT, AuthIntent.JOIN_WITH_CODE))
        assertEquals(Res.string.auth_title_account, authEntryTitle(AuthEntryScreen.ACCOUNT, null))
    }

    @Test
    fun accountSubStepsNameThemselvesInTheTopBar() {
        assertEquals(Res.string.account_reset_title, authEntryTitle(AuthEntryScreen.ACCOUNT, AuthIntent.SIGN_IN, PersonalAccountMode.RESET_PASSWORD))
        assertEquals(
            Res.string.account_verify_title,
            authEntryTitle(AuthEntryScreen.ACCOUNT, AuthIntent.REGISTER_TEAM, PersonalAccountMode.VERIFY_EMAIL),
        )
        // Main steps keep the title of the journey.
        assertEquals(Res.string.team_reg_title, authEntryTitle(AuthEntryScreen.ACCOUNT, AuthIntent.REGISTER_TEAM, PersonalAccountMode.REGISTER))
        assertNull(authEntryTitle(AuthEntryScreen.ACCOUNT, AuthIntent.SIGN_IN, PersonalAccountMode.SIGN_IN))
    }

    @Test
    fun codeScreenIsPartOfTheJoinJourneyOnlyWhenStartedFromWelcome() {
        assertEquals(Res.string.auth_title_join, authEntryTitle(AuthEntryScreen.REDEEM_INVITATION, AuthIntent.JOIN_WITH_CODE))
        assertEquals(Res.string.team_redeem_title, authEntryTitle(AuthEntryScreen.REDEEM_INVITATION, null))
    }

    @Test
    fun everyScreenBehindTheWelcomeHasATitle() {
        AuthEntryScreen.entries.filter { it != AuthEntryScreen.WELCOME }.forEach { screen ->
            kotlin.test.assertNotNull(authEntryTitle(screen, null), "missing title for $screen")
        }
    }
}
