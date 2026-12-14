package com.example.ofcapp.application

import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.auth_title_account
import ofcapp.composeapp.generated.resources.auth_title_join
import ofcapp.composeapp.generated.resources.team_redeem_title
import ofcapp.composeapp.generated.resources.team_reg_title
import ofcapp.composeapp.generated.resources.welcome_choice_sign_in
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
        assertEquals(Res.string.welcome_choice_sign_in, authEntryTitle(AuthEntryScreen.ACCOUNT, AuthIntent.SIGN_IN))
        assertEquals(Res.string.team_reg_title, authEntryTitle(AuthEntryScreen.ACCOUNT, AuthIntent.REGISTER_TEAM))
        assertEquals(Res.string.auth_title_join, authEntryTitle(AuthEntryScreen.ACCOUNT, AuthIntent.JOIN_WITH_CODE))
        assertEquals(Res.string.auth_title_account, authEntryTitle(AuthEntryScreen.ACCOUNT, null))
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
