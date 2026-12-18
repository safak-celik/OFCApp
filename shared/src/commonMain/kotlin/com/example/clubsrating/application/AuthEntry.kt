package com.example.clubsrating.application

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import clubsrating.composeapp.generated.resources.Res
import clubsrating.composeapp.generated.resources.account_delete_title
import clubsrating.composeapp.generated.resources.auth_title_account
import clubsrating.composeapp.generated.resources.auth_title_join
import clubsrating.composeapp.generated.resources.login_welcome_personal_account
import clubsrating.composeapp.generated.resources.register_team_back
import clubsrating.composeapp.generated.resources.team_hub_details
import clubsrating.composeapp.generated.resources.team_hub_title
import clubsrating.composeapp.generated.resources.team_inv_title
import clubsrating.composeapp.generated.resources.team_redeem_title
import clubsrating.composeapp.generated.resources.team_reg_title
import com.example.clubsrating.components.appDesignStyle
import com.example.clubsrating.components.appGlassBackground
import com.example.clubsrating.components.focusRing
import com.example.clubsrating.feature.account.domain.ProviderSignInLaunchers
import com.example.clubsrating.feature.account.presentation.PersonalAccountMode
import com.example.clubsrating.feature.account.presentation.PersonalAccountRoot
import com.example.clubsrating.feature.account.presentation.PersonalAccountViewModel
import com.example.clubsrating.feature.account.presentation.deletion.AccountDeletionRoot
import com.example.clubsrating.feature.account.presentation.deletion.AccountDeletionViewModel
import com.example.clubsrating.feature.account.presentation.stepTitle
import com.example.clubsrating.feature.team.presentation.details.TeamDetailsRoot
import com.example.clubsrating.feature.team.presentation.details.TeamDetailsViewModel
import com.example.clubsrating.feature.team.presentation.hub.TeamHubRoot
import com.example.clubsrating.feature.team.presentation.hub.TeamHubViewModel
import com.example.clubsrating.feature.team.presentation.hub.TeamOpenError
import com.example.clubsrating.feature.team.presentation.invitation.RedeemInvitationEvent
import com.example.clubsrating.feature.team.presentation.invitation.RedeemInvitationRoot
import com.example.clubsrating.feature.team.presentation.invitation.RedeemInvitationViewModel
import com.example.clubsrating.feature.team.presentation.invitation.TeamInvitationsRoot
import com.example.clubsrating.feature.team.presentation.invitation.TeamInvitationsViewModel
import com.example.clubsrating.feature.team.presentation.registration.TeamRegistrationEvent
import com.example.clubsrating.feature.team.presentation.registration.TeamRegistrationRoot
import com.example.clubsrating.feature.team.presentation.registration.TeamRegistrationViewModel
import com.example.clubsrating.presentation.login.welcome.WelcomeScreen
import com.example.clubsrating.utils.appScreenTransition
import com.example.clubsrating.utils.preview.AppPreview
import com.example.clubsrating.utils.preview.ScreenPreviews
import com.example.clubsrating.utils.rememberKoinGet
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Everything before a team is open: welcome, account, team overview, registration and invitations.
 * Navigation decisions live in [AuthFlow]; this only wires the screens to its transitions.
 */
@Composable
internal fun AuthEntryContent(
    flow: AuthFlow,
    signInProviders: ProviderSignInLaunchers,
    teamOpenError: TeamOpenError?,
    onAccountDeleted: () -> Unit,
) {
    val teamRegistrationViewModel: TeamRegistrationViewModel = rememberKoinGet()
    val redeemInvitationViewModel: RedeemInvitationViewModel = rememberKoinGet()
    // The account screen has steps of its own (reset, verify, ...); its step back is also what the top bar arrow does there.
    var accountStepBack by remember { mutableStateOf<(() -> Unit)?>(null) }
    var accountMode by remember { mutableStateOf<PersonalAccountMode?>(null) }

    AuthEntryScaffold(
        currentScreen = flow.screen,
        intent = flow.intent,
        journeyStep = flow.journeyStep,
        invitationTeamName = flow.invitationTeamName,
        accountMode = accountMode,
        onOpenAccount = flow::openAccount,
        onBack = {
            when (flow.screen) {
                // The registration wizard has its own steps; it requests leaving on the first one (see onExit).
                AuthEntryScreen.TEAM_REGISTRATION -> teamRegistrationViewModel.onEvent(TeamRegistrationEvent.Back)
                AuthEntryScreen.REDEEM_INVITATION -> {
                    redeemInvitationViewModel.onEvent(RedeemInvitationEvent.Reset)
                    flow.back()
                }
                AuthEntryScreen.ACCOUNT -> accountStepBack?.invoke() ?: flow.back()
                else -> flow.back()
            }
        },
    ) { screen ->
        AppScreenContainer {
            when (screen) {
                AuthEntryScreen.WELCOME -> WelcomeScreen(
                    onSignInClick = flow::chooseSignIn,
                    onRegisterTeamClick = flow::chooseRegisterTeam,
                    onInvitationClick = flow::chooseJoinWithCode,
                )
                AuthEntryScreen.ACCOUNT -> {
                    val personalAccountViewModel: PersonalAccountViewModel = rememberKoinGet()
                    PersonalAccountRoot(
                        viewModel = personalAccountViewModel,
                        preferredMode = if (flow.prefersRegistration) PersonalAccountMode.REGISTER else PersonalAccountMode.SIGN_IN,
                        providers = signInProviders,
                        onAccountVerified = {
                            flow.onAccountVerified()?.let { code -> redeemInvitationViewModel.onEvent(RedeemInvitationEvent.Resume(code)) }
                        },
                        onOpenTeams = flow::openTeams,
                        onDeleteAccount = flow::openAccountDeletion,
                        onSignedInChanged = flow::onAccountSignedIn,
                        onBackActionChanged = { accountStepBack = it },
                        onModeChanged = { accountMode = it },
                        showSessionInvalid = flow.isSessionInvalid,
                        onSessionInvalidShown = flow::onSessionInvalidShown,
                    )
                }
                AuthEntryScreen.ACCOUNT_DELETION -> {
                    val accountDeletionViewModel: AccountDeletionViewModel = rememberKoinGet()
                    AccountDeletionRoot(
                        viewModel = accountDeletionViewModel,
                        providers = signInProviders,
                        onDeleted = {
                            onAccountDeleted()
                            flow.onAccountDeleted()
                        },
                    )
                }
                AuthEntryScreen.TEAM_HUB -> {
                    val teamHubViewModel: TeamHubViewModel = rememberKoinGet()
                    TeamHubRoot(
                        viewModel = teamHubViewModel,
                        openError = teamOpenError,
                        onOpenDetails = { team -> flow.openTeamDetails(AuthFlowTeam(team.teamId, team.displayName)) },
                        onRegisterTeam = flow::openTeamRegistration,
                        onRedeemInvitation = flow::openRedeemFromHub,
                    )
                }
                AuthEntryScreen.TEAM_DETAILS -> {
                    val teamDetailsViewModel: TeamDetailsViewModel = rememberKoinGet()
                    TeamDetailsRoot(
                        viewModel = teamDetailsViewModel,
                        teamId = flow.selectedTeam?.id.orEmpty(),
                        teamName = flow.selectedTeam?.name.orEmpty(),
                        onManageInvitations = flow::openInvitations,
                        onTeamClosed = flow::onTeamClosed,
                    )
                }
                AuthEntryScreen.TEAM_INVITATIONS -> {
                    val teamInvitationsViewModel: TeamInvitationsViewModel = rememberKoinGet()
                    TeamInvitationsRoot(
                        viewModel = teamInvitationsViewModel,
                        teamId = flow.selectedTeam?.id.orEmpty(),
                        teamName = flow.selectedTeam?.name.orEmpty(),
                    )
                }
                AuthEntryScreen.REDEEM_INVITATION -> RedeemInvitationRoot(
                    viewModel = redeemInvitationViewModel,
                    onAccountRequired = flow::requireAccountForInvitation,
                    onFinished = {
                        redeemInvitationViewModel.onEvent(RedeemInvitationEvent.Reset)
                        flow.onInvitationRedeemed()
                    },
                )
                AuthEntryScreen.TEAM_REGISTRATION -> TeamRegistrationRoot(
                    viewModel = teamRegistrationViewModel,
                    onFinished = {
                        teamRegistrationViewModel.onEvent(TeamRegistrationEvent.Reset)
                        flow.onTeamRegistered()
                    },
                    onExit = {
                        teamRegistrationViewModel.onEvent(TeamRegistrationEvent.Reset)
                        flow.back()
                    },
                )
            }
        }
    }
}

@Composable
private fun AuthEntryScaffold(
    currentScreen: AuthEntryScreen,
    onBack: () -> Unit,
    intent: AuthIntent?,
    journeyStep: JourneyStep?,
    invitationTeamName: String? = null,
    accountMode: PersonalAccountMode? = null,
    onOpenAccount: () -> Unit = {},
    content: @Composable (AuthEntryScreen) -> Unit,
) {
    val title = authEntryTitle(currentScreen, intent, accountMode)?.let { stringResource(it) }.orEmpty()

    // System back (Android gesture/button) takes the same step back as the arrow in the top bar.
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        // Welcome and the team overview are the roots: back there leaves the app like on any home screen.
        isBackEnabled = currentScreen != AuthEntryScreen.WELCOME && currentScreen != AuthEntryScreen.TEAM_HUB,
        onBackCompleted = onBack,
    )

    val style = appDesignStyle()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            if (currentScreen != AuthEntryScreen.WELCOME) {
                Column {
                    // Same top bar surface as the main app, so the glass gradient continues without a seam.
                    CenterAlignedTopAppBar(
                        modifier = Modifier.appGlassBackground(),
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = style.topBarContainerColor),
                        title = { Text(text = title) },
                        navigationIcon = {
                            if (currentScreen != AuthEntryScreen.TEAM_HUB) {
                                IconButton(onClick = onBack, modifier = Modifier.focusRing(CircleShape)) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(Res.string.register_team_back),
                                    )
                                }
                            }
                        },
                        actions = {
                            if (currentScreen == AuthEntryScreen.TEAM_HUB) {
                                IconButton(onClick = onOpenAccount, modifier = Modifier.focusRing(CircleShape)) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = stringResource(Res.string.auth_title_account),
                                    )
                                }
                            }
                        },
                    )
                    journeyStep?.let { JourneyStepBanner(step = it, teamName = invitationTeamName) }
                }
            }
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            AnimatedContent(
                targetState = currentScreen,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = {
                    appScreenTransition(forward = targetState.ordinal > initialState.ordinal)
                },
                label = "AuthEntryScreenTransition",
            ) { targetScreen ->
                content(targetScreen)
            }
        }
    }
}

@ScreenPreviews
@Composable
private fun AuthEntryScaffoldPreview() {
    AppPreview {
        AuthEntryScaffold(
            currentScreen = AuthEntryScreen.ACCOUNT,
            onBack = {},
            intent = AuthIntent.REGISTER_TEAM,
            journeyStep = AuthJourney.registerAccount,
        ) {
            AppScreenContainer {
                Text(
                    text = stringResource(Res.string.login_welcome_personal_account),
                    modifier = Modifier.semantics {
                        heading()
                    },
                    style = MaterialTheme.typography.titleLarge,
                )
            }
        }
    }
}

/** Top bar title; the account and code screens name the journey chosen on the welcome screen. Welcome has no bar. */
internal fun authEntryTitle(
    screen: AuthEntryScreen,
    intent: AuthIntent?,
    accountMode: PersonalAccountMode? = null,
): StringResource? = when (screen) {
    AuthEntryScreen.WELCOME -> null
    // A sub-step of the account (reset, verify, ...) names itself; otherwise the title names the journey.
    AuthEntryScreen.ACCOUNT -> accountMode?.stepTitle ?: when (intent) {
        // The sign-in form carries its own headline; a second title in the bar would repeat it.
        AuthIntent.SIGN_IN -> null
        AuthIntent.REGISTER_TEAM -> Res.string.team_reg_title
        AuthIntent.JOIN_WITH_CODE -> Res.string.auth_title_join
        null -> Res.string.auth_title_account
    }
    AuthEntryScreen.TEAM_REGISTRATION -> Res.string.team_reg_title
    AuthEntryScreen.TEAM_HUB -> Res.string.team_hub_title
    AuthEntryScreen.TEAM_DETAILS -> Res.string.team_hub_details
    AuthEntryScreen.TEAM_INVITATIONS -> Res.string.team_inv_title
    AuthEntryScreen.REDEEM_INVITATION -> if (intent == AuthIntent.JOIN_WITH_CODE) Res.string.auth_title_join else Res.string.team_redeem_title
    AuthEntryScreen.ACCOUNT_DELETION -> Res.string.account_delete_title
}
