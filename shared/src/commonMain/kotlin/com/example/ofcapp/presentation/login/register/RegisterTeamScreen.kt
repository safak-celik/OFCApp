package com.example.ofcapp.presentation.login.register

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.AuthAnalyticsEvent
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.components.AppGlassSurface
import com.example.ofcapp.components.AppStateHeader
import com.example.ofcapp.components.appDesignStyle
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.feature.poll.presentation.ParticipantItemCard
import com.example.ofcapp.presentation.storymode.StoryProgressIndicator
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import com.example.ofcapp.utils.preview.ScreenPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.common_clear_text
import ofcapp.composeapp.generated.resources.login_club_label
import ofcapp.composeapp.generated.resources.login_club_search_loading
import ofcapp.composeapp.generated.resources.register_team_already_registered
import ofcapp.composeapp.generated.resources.register_team_contact_missing
import ofcapp.composeapp.generated.resources.register_team_continue
import ofcapp.composeapp.generated.resources.register_team_description
import ofcapp.composeapp.generated.resources.register_team_email_description
import ofcapp.composeapp.generated.resources.register_team_email_label
import ofcapp.composeapp.generated.resources.register_team_hosts_description
import ofcapp.composeapp.generated.resources.register_team_hosts_label
import ofcapp.composeapp.generated.resources.register_team_hosts_title
import ofcapp.composeapp.generated.resources.register_team_missing_email_body
import ofcapp.composeapp.generated.resources.register_team_missing_email_subject
import ofcapp.composeapp.generated.resources.register_team_missing_hint
import ofcapp.composeapp.generated.resources.register_team_next
import ofcapp.composeapp.generated.resources.register_team_open_email
import ofcapp.composeapp.generated.resources.register_team_open_email_error
import ofcapp.composeapp.generated.resources.register_team_players_loading
import ofcapp.composeapp.generated.resources.register_team_registration_done
import ofcapp.composeapp.generated.resources.register_team_search_label
import ofcapp.composeapp.generated.resources.register_team_step_email_title
import ofcapp.composeapp.generated.resources.register_team_step_label
import ofcapp.composeapp.generated.resources.register_team_step_team_title
import ofcapp.composeapp.generated.resources.register_team_success_title
import ofcapp.composeapp.generated.resources.register_team_to_login
import org.jetbrains.compose.resources.stringResource

@Composable
fun RegisterTeamScreen(
    viewModel: RegisterTeamScreenViewModel,
    onTeamRegistered: (String) -> Unit,
    onLoginClick: () -> Unit,
) {
    TrackScreenView(AnalyticsScreen.REGISTER_TEAM)
    val state = viewModel.state
    val uriHandler = LocalUriHandler.current

    val openEmailApp = rememberEmailAppLauncher {
        viewModel.onEvent(RegisterTeamScreenEvent.EmailAppError(true))
    }

    AnimatedContent(
        targetState = state.isRegistrationComplete,
        modifier = Modifier.fillMaxSize().clipToBounds(),
        transitionSpec = { registrationSlideTransition(forward = targetState) },
        label = "RegistrationSuccessTransition",
    ) { isComplete ->
        RegisterTeamScreenContent(
            state.copy(isRegistrationComplete = isComplete),
            onEvent = {
                if (it == RegisterTeamScreenEvent.SubmitRegistration) {
                    AnalyticsManager.logEvent(AuthAnalyticsEvent.REGISTER_SUBMIT_CLICKED)
                }
                viewModel.onEvent(it)
            },
            onLoginClick = onLoginClick,
            onOpenUri = {
                AnalyticsManager.logEvent(AuthAnalyticsEvent.SUPPORT_MAIL_CLICKED)
                uriHandler.openUri(it)
            },
            onOpenEmailApp = {
                viewModel.onEvent(RegisterTeamScreenEvent.EmailAppError(false))
                openEmailApp()
            },
            onSuccessLogin = {
                state.selectedClub?.let { club -> onTeamRegistered(club.key) }
            },
        )
    }
}

private fun registrationSlideTransition(forward: Boolean): ContentTransform {
    val direction = if (forward) 1 else -1
    val animation = tween<IntOffset>(durationMillis = 280, easing = FastOutSlowInEasing)
    return slideInHorizontally(animation) { direction * it } togetherWith
            slideOutHorizontally(animation) { -direction * it }
}

@Composable
private fun RegisterTeamScreenContent(
    state: RegisterTeamScreenViewState,
    onEvent: (RegisterTeamScreenEvent) -> Unit,
    onLoginClick: () -> Unit,
    onOpenUri: (String) -> Unit,
    onOpenEmailApp: () -> Unit,
    onSuccessLogin: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var dropdownAnchorWidthPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    if (state.isRegistrationComplete) {
        Column(
            modifier = Modifier.fillMaxSize().imePadding(),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                AppStateHeader(
                    title = stringResource(Res.string.register_team_success_title),
                    description = stringResource(Res.string.register_team_registration_done),
                    icon = Icons.Default.Check,
                )
                if (state.emailAppError) {
                    Text(
                        text = stringResource(Res.string.register_team_open_email_error),
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            PrimaryButton(
                text = stringResource(Res.string.register_team_open_email),
                onClick = onOpenEmailApp,
                modifier = Modifier.fillMaxWidth(),
            )
            SecondaryButton(
                text = stringResource(Res.string.register_team_to_login),
                onClick = onSuccessLogin,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxSize().imePadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
    ) {
        StoryProgressIndicator(
            currentPage = state.step.ordinal,
            pageCount = RegistrationStep.entries.size,
            currentProgress = 0f,
            modifier = Modifier.fillMaxWidth().padding(vertical = DimensionsImplementation.spacing.spacingS),
        )
        AnimatedContent(
            targetState = state.step,
            modifier = Modifier.weight(1f).fillMaxWidth().clipToBounds(),
            transitionSpec = { registrationSlideTransition(forward = targetState.ordinal > initialState.ordinal) },
            label = "RegistrationStepTransition",
        ) { step ->
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (step == RegistrationStep.TEAM) {
                    RegistrationStepCard(
                        stepNumber = 1,
                        title = stringResource(Res.string.register_team_step_team_title),
                        description = stringResource(Res.string.register_team_description),
                        icon = Icons.Rounded.Search,
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = expanded,
                            onExpandedChange = { shouldExpand -> expanded = shouldExpand },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            val glassContainerColor = appDesignStyle().surfaceColor
                            OutlinedTextField(
                                singleLine = true,
                                value = state.teamSearchQuery,
                                onValueChange = {
                                    onEvent(RegisterTeamScreenEvent.UpdateTeamSearchQuery(it))
                                    expanded = true
                                },
                                label = { Text(stringResource(Res.string.register_team_search_label)) },
                                shape = RoundedCornerShape(12.dp),
                                colors =
                                    TextFieldDefaults.colors(
                                        focusedIndicatorColor = AppColors.PrimaryDarkColor,
                                        focusedContainerColor = glassContainerColor,
                                        unfocusedContainerColor = glassContainerColor,
                                        disabledContainerColor = glassContainerColor,
                                        errorContainerColor = glassContainerColor,
                                        focusedLabelColor = AppColors.PrimaryDarkColor,
                                    ),
                                trailingIcon = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (state.teamSearchQuery.isNotEmpty()) {
                                            IconButton(
                                                onClick = { onEvent(RegisterTeamScreenEvent.UpdateTeamSearchQuery("")) },
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = stringResource(Res.string.common_clear_text),
                                                )
                                            }
                                        }
                                        if (state.isTeamsLoading) {
                                            CircularProgressIndicator(
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                                    }
                                },
                                modifier =
                                    Modifier
                                        .menuAnchor(
                                            type = ExposedDropdownMenuAnchorType.PrimaryEditable,
                                            enabled = true,
                                        ).onGloballyPositioned { coordinates ->
                                            dropdownAnchorWidthPx = coordinates.size.width
                                        }.fillMaxWidth(),
                            )

                            DropdownMenu(
                                expanded = expanded,
                                onDismissRequest = { expanded = false },
                                properties = PopupProperties(focusable = false),
                                containerColor = glassContainerColor,
                                shape = RoundedCornerShape(12.dp),
                                tonalElevation = DimensionsImplementation.spacing.spacing3XS,
                                shadowElevation = DimensionsImplementation.spacing.spacingXXS,
                                modifier =
                                    Modifier
                                        .heightIn(max = 300.dp)
                                        .then(
                                            if (dropdownAnchorWidthPx > 0) {
                                                Modifier.width(with(density) { dropdownAnchorWidthPx.toDp() })
                                            } else {
                                                Modifier
                                            },
                                        ),
                            ) {
                                if (state.isTeamsLoading && state.filteredClubs.isEmpty()) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = stringResource(Res.string.login_club_search_loading),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        },
                                        onClick = {},
                                        enabled = false,
                                    )
                                } else if (state.searchError != null && state.filteredClubs.isEmpty()) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = state.searchError,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        },
                                        onClick = {},
                                        enabled = false,
                                    )
                                } else {
                                    state.filteredClubs.forEachIndexed { index, club ->
                                        val isSelected = club.key == state.selectedClubKey
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = club.displayName,
                                                    color = if (isSelected) AppColors.PrimaryDarkColor else MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                    fontStyle = if (isSelected) FontStyle.Italic else FontStyle.Normal,
                                                )
                                            },
                                            trailingIcon = {
                                                if (isSelected) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = AppColors.PrimaryDarkColor,
                                                    )
                                                }
                                            },
                                            colors =
                                                MenuDefaults.itemColors(
                                                    textColor = MaterialTheme.colorScheme.onSurface,
                                                    trailingIconColor = MaterialTheme.colorScheme.primary,
                                                ),
                                            onClick = {
                                                onEvent(RegisterTeamScreenEvent.SelectTeam(club.key))
                                                expanded = false
                                                focusManager.clearFocus()
                                            },
                                        )
                                        if (index < state.filteredClubs.lastIndex) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                        }
                                    }
                                }
                            }
                        }

                        if (state.canContactAboutMissingTeam) {
                            Text(
                                text = stringResource(Res.string.register_team_missing_hint),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (state.selectedClubAlreadyRegistered) {
                            Text(
                                text = stringResource(Res.string.register_team_already_registered),
                                color = AppColors.ErrorColor,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }

                if (step == RegistrationStep.HOSTS) {
                    RegistrationStepCard(
                        stepNumber = 2,
                        title = stringResource(Res.string.register_team_hosts_title),
                        description = stringResource(Res.string.register_team_hosts_description),
                        icon = Icons.Rounded.AdminPanelSettings,
                    ) {
                        if (state.isPlayersLoading) {
                            CircularProgressIndicator()
                            Text(
                                text = stringResource(Res.string.register_team_players_loading),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
                            ) {
                                state.players.forEach { playerName ->
                                    ParticipantItemCard(
                                        playerName = playerName,
                                        isSelected = playerName in state.selectedHostPlayers,
                                        onToggle = { onEvent(RegisterTeamScreenEvent.ToggleHostPlayer(playerName)) },
                                    )
                                }
                            }
                        }
                    }
                }

                if (step == RegistrationStep.EMAIL) {
                    RegistrationStepCard(
                        stepNumber = 3,
                        title = stringResource(Res.string.register_team_step_email_title),
                        description = stringResource(Res.string.register_team_email_description),
                        icon = Icons.Rounded.Email,
                    ) {
                        OutlinedTextField(
                            value = state.email,
                            onValueChange = { onEvent(RegisterTeamScreenEvent.UpdateEmail(it)) },
                            label = { Text(stringResource(Res.string.register_team_email_label)) },
                            keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors =
                                TextFieldDefaults.colors(
                                    focusedIndicatorColor = AppColors.PrimaryDarkColor,
                                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    focusedLabelColor = AppColors.PrimaryDarkColor,
                                ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    state.selectedClub?.let { club ->
                        RegistrationSummary(
                            clubName = club.displayName,
                            hostNames = state.players.filter { it in state.selectedHostPlayers }.joinToString(", "),
                        )
                    }
                }

                if (step != RegistrationStep.TEAM && state.registrationError != null) {
                    Text(
                        text = state.registrationError,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (state.isRegistering) {
                    CircularProgressIndicator()
                }
            }
        }
        PrimaryButton(
            text = stringResource(
                if (state.step == RegistrationStep.EMAIL) Res.string.register_team_continue else Res.string.register_team_next,
            ),
            enabled = state.canContinue,
            onClick = {
                focusManager.clearFocus()
                onEvent(
                    if (state.step == RegistrationStep.EMAIL) {
                        RegisterTeamScreenEvent.SubmitRegistration
                    } else {
                        RegisterTeamScreenEvent.NextStep
                    },
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (state.step == RegistrationStep.TEAM && state.selectedClubAlreadyRegistered) {
            SecondaryButton(
                text = stringResource(Res.string.register_team_to_login),
                onClick = onLoginClick,
                modifier = Modifier.fillMaxWidth(),
            )
        } else if (state.step == RegistrationStep.TEAM && state.canContactAboutMissingTeam) {
            val subject = stringResource(Res.string.register_team_missing_email_subject)
            val body = stringResource(Res.string.register_team_missing_email_body, state.teamSearchQuery.trim())
            SecondaryButton(
                text = stringResource(Res.string.register_team_contact_missing),
                onClick = { onOpenUri(buildMissingTeamMailUri(subject, body)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun RegistrationStepCard(
    stepNumber: Int,
    title: String,
    description: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
    ) {
        AppGlassSurface(
            modifier = Modifier.padding(top = DimensionsImplementation.spacing.spacingXS).size(72.dp),
            shape = MaterialTheme.shapes.extraLarge,
            legacyContainerColor = MaterialTheme.colorScheme.primaryContainer,
            legacyBorder = null,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.Center).size(34.dp),
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing2XS),
        ) {
            Text(
                text = stringResource(Res.string.register_team_step_label, stepNumber),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = DimensionsImplementation.spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            content()
        }
    }
}

@Composable
private fun RegistrationSummary(
    clubName: String,
    hostNames: String,
) {
    AppGlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        legacyContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(DimensionsImplementation.spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS),
        ) {
            RegistrationSummaryRow(
                icon = Icons.Rounded.Groups,
                label = stringResource(Res.string.login_club_label),
                value = clubName,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            RegistrationSummaryRow(
                icon = Icons.Rounded.AdminPanelSettings,
                label = stringResource(Res.string.register_team_hosts_label),
                value = hostNames,
            )
        }
    }
}

@Composable
private fun RegistrationSummaryRow(
    icon: ImageVector,
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(text = value, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@ScreenPreviews
@Composable
private fun RegisterTeamScreenPreview() {
    AppPreview {
        RegisterTeamScreenContent(
            state =
                RegisterTeamScreenViewState.empty().copy(
                    clubs = listOf(ClubDefinition("preview", "0", "common-gen5", "Example FC")),
                    selectedClubKey = "preview",
                    teamSearchQuery = "Example FC",
                    players = listOf("Alex", "Sam", "Jordan"),
                    selectedHostPlayers = setOf("Alex"),
                    email = "alex@example.com",
                ),
            onEvent = {},
            onLoginClick = {},
            onOpenUri = {},
            onOpenEmailApp = {},
            onSuccessLogin = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun RegisterTeamSearchPreview() {
    AppPreview {
        RegisterTeamScreenContent(
            RegisterTeamScreenViewState.empty().copy(teamSearchQuery = "Example FC", isTeamsLoading = true),
            {},
            {},
            {},
            {},
            {},
        )
    }
}

@ScreenPreviews
@Composable
private fun RegisterTeamSuccessPreview() {
    AppPreview {
        RegisterTeamScreenContent(
            state = RegisterTeamScreenViewState.empty().copy(isRegistrationComplete = true),
            onEvent = {},
            onLoginClick = {},
            onOpenUri = {},
            onOpenEmailApp = {},
            onSuccessLogin = {},
        )
    }
}

@ScreenPreviews
@Composable
private fun RegisterTeamHostsPreview() {
    RegistrationStepPreview(RegistrationStep.HOSTS)
}

@ScreenPreviews
@Composable
private fun RegisterTeamEmailPreview() {
    RegistrationStepPreview(RegistrationStep.EMAIL)
}

@Composable
private fun RegistrationStepPreview(step: RegistrationStep) {
    AppPreview {
        RegisterTeamScreenContent(
            state = RegisterTeamScreenViewState.empty().copy(
                clubs = listOf(ClubDefinition("preview", "0", "common-gen5", "Example FC")),
                selectedClubKey = "preview",
                players = listOf("Alex", "Sam", "Jordan"),
                selectedHostPlayers = setOf("Alex", "Sam"),
                email = "alex@example.com",
                step = step,
            ),
            onEvent = {},
            onLoginClick = {},
            onOpenUri = {},
            onOpenEmailApp = {},
            onSuccessLogin = {},
        )
    }
}

@ComponentPreviews
@Composable
private fun RegistrationStepCardPreview() = AppPreview {
    Surface {
        RegistrationStepCard(
            stepNumber = 1,
            title = "Mannschaft auswählen",
            description = "Suche nach deinem Team.",
            icon = Icons.Rounded.Search,
        ) {
            Text("Step content goes here.")
        }
    }
}

private fun buildMissingTeamMailUri(
    subject: String,
    body: String,
): String = "mailto:$TEAM_REGISTRATION_CONTACT_EMAIL" +
        "?subject=${subject.encodeMailToQueryValue()}" +
        "&body=${body.encodeMailToQueryValue()}"

private fun String.encodeMailToQueryValue(): String = buildString {
    this@encodeMailToQueryValue.forEach { char ->
        when {
            char.isLetterOrDigit() -> append(char)
            char == ' ' -> append("%20")
            char == '\n' -> append("%0D%0A")
            char in "-_.~" -> append(char)
            char.code <= 0x7F ->
                append("%").append(
                    char.code
                        .toString(16)
                        .uppercase()
                        .padStart(2, '0'),
                )

            else -> append(char)
        }
    }
}

private const val TEAM_REGISTRATION_CONTACT_EMAIL = "safak199244@googlemail.com"
