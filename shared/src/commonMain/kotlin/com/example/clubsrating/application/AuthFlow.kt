package com.example.clubsrating.application

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/** Screens before a team is open. The order drives the direction of the screen transition. */
internal enum class AuthEntryScreen {
    WELCOME,
    ACCOUNT,
    TEAM_HUB,
    TEAM_REGISTRATION,
    TEAM_DETAILS,
    TEAM_INVITATIONS,
    REDEEM_INVITATION,
    ACCOUNT_DELETION,
}

/** Team whose details or invitations are shown. */
internal data class AuthFlowTeam(val id: String, val name: String)

/**
 * Navigation state of the sign-in/registration area: current screen, the intent chosen on the welcome screen
 * and an invitation code waiting for the account. Every step forward and back is a named transition here,
 * so the screens only report what happened. Survives configuration changes and process death via [Saver].
 */
@Stable
internal class AuthFlow private constructor(
    screen: AuthEntryScreen,
    intent: AuthIntent?,
    pendingInvitationCode: String?,
    redeemReturnScreen: AuthEntryScreen,
    selectedTeam: AuthFlowTeam?,
    isSessionInvalid: Boolean,
    invitationTeamName: String? = null,
) {
    constructor() : this(AuthEntryScreen.WELCOME, null, null, AuthEntryScreen.WELCOME, null, false)

    var screen by mutableStateOf(screen)
        private set

    /** Chosen on the welcome screen; consumed once the account is ready so revisiting the account screen does not jump. */
    var intent by mutableStateOf(intent)
        private set

    var selectedTeam by mutableStateOf(selectedTeam)
        private set

    /** The stored sign-in was rejected by the server and dropped; the account screen explains it once. */
    var isSessionInvalid by mutableStateOf(isSessionInvalid)
        private set

    /** The account screen currently shows a signed-in account; going back from it then leads to the teams. */
    var isAccountSignedIn by mutableStateOf(false)
        private set

    private var showAccountOnNextStart = false

    // Invitation entered before sign-in; redeemed automatically once the account is verified.
    private var pendingInvitationCode by mutableStateOf(pendingInvitationCode)

    /** Team of the pending invitation, shown on the account step ("Afterwards you join X"). */
    var invitationTeamName by mutableStateOf(invitationTeamName)
        private set

    // Where back leads from the code screen: welcome (start of the journey) or the team overview.
    private var redeemReturnScreen by mutableStateOf(redeemReturnScreen)

    /** Progress hint for the two-step journeys started on the welcome screen. */
    val journeyStep: JourneyStep?
        get() = when (intent) {
            AuthIntent.REGISTER_TEAM -> when (screen) {
                AuthEntryScreen.ACCOUNT -> AuthJourney.registerAccount
                AuthEntryScreen.TEAM_REGISTRATION -> AuthJourney.registerClub
                else -> null
            }
            AuthIntent.JOIN_WITH_CODE -> when (screen) {
                AuthEntryScreen.REDEEM_INVITATION -> AuthJourney.joinCode
                AuthEntryScreen.ACCOUNT -> AuthJourney.joinAccount
                else -> null
            }
            AuthIntent.SIGN_IN, null -> null
        }

    /** New hosts and invited players usually have no account yet; everyone else signs in. */
    val prefersRegistration: Boolean
        get() = intent == AuthIntent.REGISTER_TEAM || intent == AuthIntent.JOIN_WITH_CODE

    // Welcome screen

    fun chooseSignIn() {
        intent = AuthIntent.SIGN_IN
        screen = AuthEntryScreen.ACCOUNT
    }

    fun chooseRegisterTeam() {
        intent = AuthIntent.REGISTER_TEAM
        screen = AuthEntryScreen.ACCOUNT
    }

    fun chooseJoinWithCode() {
        intent = AuthIntent.JOIN_WITH_CODE
        redeemReturnScreen = AuthEntryScreen.WELCOME
        screen = AuthEntryScreen.REDEEM_INVITATION
    }

    // Account

    /** On start and after leaving a team: unverified accounts finish verification, verified ones go to their teams. */
    fun onStoredAccount(isVerified: Boolean) {
        when {
            !isVerified -> screen = AuthEntryScreen.ACCOUNT
            showAccountOnNextStart -> {
                showAccountOnNextStart = false
                screen = AuthEntryScreen.ACCOUNT
            }
            screen == AuthEntryScreen.WELCOME || screen == AuthEntryScreen.ACCOUNT -> screen = AuthEntryScreen.TEAM_HUB
        }
    }

    /** Continues the chosen journey. Returns the invitation code that has to be redeemed now, if one was waiting. */
    fun onAccountVerified(): String? {
        val code = pendingInvitationCode
        when {
            code != null -> {
                pendingInvitationCode = null
                invitationTeamName = null
                intent = null
                redeemReturnScreen = AuthEntryScreen.TEAM_HUB
                screen = AuthEntryScreen.REDEEM_INVITATION
            }
            // Account ready: continue straight with the club selection (step 2 of 2).
            intent == AuthIntent.REGISTER_TEAM -> screen = AuthEntryScreen.TEAM_REGISTRATION
            intent != null -> {
                intent = null
                screen = AuthEntryScreen.TEAM_HUB
            }
        }
        return code
    }

    /** Deleted, disabled or revoked elsewhere: start over with the sign-in, wherever the user was. */
    fun onSessionInvalid() {
        pendingInvitationCode = null
        invitationTeamName = null
        intent = null
        isSessionInvalid = true
        screen = AuthEntryScreen.ACCOUNT
    }

    fun onSessionInvalidShown() {
        isSessionInvalid = false
    }

    /** Reported by the account screen whenever it shows (or stops showing) a signed-in account. */
    fun onAccountSignedIn(signedIn: Boolean) {
        isAccountSignedIn = signedIn
    }

    /** From the team overview: the signed-in account with logout, email change and deletion. */
    fun openAccount() {
        screen = AuthEntryScreen.ACCOUNT
    }

    fun openAccountDeletion() {
        screen = AuthEntryScreen.ACCOUNT_DELETION
    }

    fun onAccountDeleted() = onSignedOut()

    /** The settings send the user to the account screen: it opens instead of the team overview once the team is left. */
    fun requestAccountScreen() {
        showAccountOnNextStart = true
    }

    /** Signed out (or deleted): start over at the welcome screen. */
    fun onSignedOut() {
        pendingInvitationCode = null
        invitationTeamName = null
        intent = null
        showAccountOnNextStart = false
        screen = AuthEntryScreen.WELCOME
    }

    // Teams

    fun openTeams() {
        screen = AuthEntryScreen.TEAM_HUB
    }

    fun openTeamDetails(team: AuthFlowTeam) {
        selectedTeam = team
        screen = AuthEntryScreen.TEAM_DETAILS
    }

    fun openInvitations() {
        screen = AuthEntryScreen.TEAM_INVITATIONS
    }

    fun onTeamClosed() {
        screen = AuthEntryScreen.TEAM_HUB
    }

    fun openTeamRegistration() {
        screen = AuthEntryScreen.TEAM_REGISTRATION
    }

    fun onTeamRegistered() {
        intent = null
        screen = AuthEntryScreen.TEAM_HUB
    }

    // Invitations

    fun openRedeemFromHub() {
        redeemReturnScreen = AuthEntryScreen.TEAM_HUB
        screen = AuthEntryScreen.REDEEM_INVITATION
    }

    /** The code is valid but needs an account first; it is redeemed after verification. */
    fun requireAccountForInvitation(
        code: String,
        teamName: String? = null,
    ) {
        pendingInvitationCode = code
        invitationTeamName = teamName
        screen = AuthEntryScreen.ACCOUNT
    }

    fun onInvitationRedeemed() {
        screen = AuthEntryScreen.TEAM_HUB
    }

    /** One step back (top bar arrow and system back). Sub-steps inside a screen are handled by that screen first. */
    fun back() {
        when (screen) {
            AuthEntryScreen.WELCOME -> Unit
            AuthEntryScreen.ACCOUNT -> if (isAccountSignedIn) {
                // The signed-in account was opened from the teams (or is the next step after them): back means there.
                screen = AuthEntryScreen.TEAM_HUB
            } else {
                pendingInvitationCode = null
                invitationTeamName = null
                if (intent == AuthIntent.JOIN_WITH_CODE) {
                    // Back to the code step of the same journey.
                    redeemReturnScreen = AuthEntryScreen.WELCOME
                    screen = AuthEntryScreen.REDEEM_INVITATION
                } else {
                    intent = null
                    screen = AuthEntryScreen.WELCOME
                }
            }
            // The team overview is the home of a signed-in account; the account is reached from its top bar.
            AuthEntryScreen.TEAM_HUB -> Unit
            AuthEntryScreen.TEAM_REGISTRATION -> {
                intent = null
                screen = AuthEntryScreen.TEAM_HUB
            }
            AuthEntryScreen.TEAM_DETAILS -> screen = AuthEntryScreen.TEAM_HUB
            AuthEntryScreen.TEAM_INVITATIONS -> screen = AuthEntryScreen.TEAM_DETAILS
            AuthEntryScreen.REDEEM_INVITATION -> {
                if (redeemReturnScreen == AuthEntryScreen.WELCOME) intent = null
                screen = redeemReturnScreen
            }
            AuthEntryScreen.ACCOUNT_DELETION -> screen = AuthEntryScreen.ACCOUNT
        }
    }

    companion object {
        val Saver = listSaver(
            save = { flow ->
                listOf(
                    flow.screen.name,
                    flow.intent?.name,
                    flow.pendingInvitationCode,
                    flow.redeemReturnScreen.name,
                    flow.selectedTeam?.id,
                    flow.selectedTeam?.name,
                    flow.isSessionInvalid.toString(),
                    flow.invitationTeamName,
                )
            },
            restore = { values ->
                val teamId = values[4]
                AuthFlow(
                    screen = AuthEntryScreen.valueOf(checkNotNull(values[0])),
                    intent = values[1]?.let(AuthIntent::valueOf),
                    pendingInvitationCode = values[2],
                    redeemReturnScreen = AuthEntryScreen.valueOf(checkNotNull(values[3])),
                    selectedTeam = teamId?.let { AuthFlowTeam(it, values[5].orEmpty()) },
                    isSessionInvalid = values.getOrNull(6) == "true",
                    invitationTeamName = values.getOrNull(7),
                )
            },
        )
    }
}

@Composable
internal fun rememberAuthFlow(): AuthFlow = rememberSaveable(saver = AuthFlow.Saver) { AuthFlow() }
