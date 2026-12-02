package com.example.ofcapp.presentation.login.register

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.AuthAnalyticsEvent
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.components.appGlassPalette
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.presentation.poll.ParticipantItemCard
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ComponentPreviews
import com.example.ofcapp.utils.preview.ScreenPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.common_clear_text
import ofcapp.composeapp.generated.resources.login_club_search_loading
import ofcapp.composeapp.generated.resources.register_team_already_registered
import ofcapp.composeapp.generated.resources.register_team_contact_missing
import ofcapp.composeapp.generated.resources.register_team_continue
import ofcapp.composeapp.generated.resources.register_team_description
import ofcapp.composeapp.generated.resources.register_team_email_description
import ofcapp.composeapp.generated.resources.register_team_email_label
import ofcapp.composeapp.generated.resources.register_team_hosts_description
import ofcapp.composeapp.generated.resources.register_team_hosts_title
import ofcapp.composeapp.generated.resources.register_team_missing_email_body
import ofcapp.composeapp.generated.resources.register_team_missing_email_subject
import ofcapp.composeapp.generated.resources.register_team_missing_hint
import ofcapp.composeapp.generated.resources.register_team_players_loading
import ofcapp.composeapp.generated.resources.register_team_registration_done
import ofcapp.composeapp.generated.resources.register_team_search_label
import ofcapp.composeapp.generated.resources.register_team_step_email_title
import ofcapp.composeapp.generated.resources.register_team_step_label
import ofcapp.composeapp.generated.resources.register_team_step_team_title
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

    LaunchedEffect(state.isRegistrationComplete) {
        if (state.isRegistrationComplete) {
            state.selectedClub?.let { club -> onTeamRegistered(club.key) }
        }
    }

    RegisterTeamScreenContent(
        state,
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
    )
}

@Composable
private fun RegisterTeamScreenContent(
    state: RegisterTeamScreenViewState,
    onEvent: (RegisterTeamScreenEvent) -> Unit,
    onLoginClick: () -> Unit,
    onOpenUri: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var dropdownAnchorWidthPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val teamStepComplete = state.selectedClub != null && !state.selectedClubAlreadyRegistered
    val hostStepEnabled = teamStepComplete && (state.players.isNotEmpty() || state.isPlayersLoading)
    val hostStepComplete = state.selectedHostPlayers.isNotEmpty()
    val emailStepComplete = state.email.trim().contains("@")

    Column(
        modifier =
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS, Alignment.Top),
    ) {
        RegistrationStepCard(
            stepNumber = 1,
            title = stringResource(Res.string.register_team_step_team_title),
            description = stringResource(Res.string.register_team_description),
            isComplete = teamStepComplete,
            isActive = !teamStepComplete,
            isEnabled = true,
        ) {
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { shouldExpand -> expanded = shouldExpand },
                modifier = Modifier.fillMaxWidth(),
            ) {
                val glass = appGlassPalette()
                val glassContainerColor =
                    if (glass.isEnabled) glass.containerColor else MaterialTheme.colorScheme.surface
                OutlinedTextField(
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
                val missingTeamMailSubject = stringResource(Res.string.register_team_missing_email_subject)
                val missingTeamMailBody =
                    stringResource(
                        Res.string.register_team_missing_email_body,
                        state.teamSearchQuery.trim(),
                    )

                Text(
                    text = stringResource(Res.string.register_team_missing_hint),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
                SecondaryButton(
                    text = stringResource(Res.string.register_team_contact_missing),
                    onClick = {
                        onOpenUri(
                            buildMissingTeamMailUri(
                                subject = missingTeamMailSubject,
                                body = missingTeamMailBody,
                            ),
                        )
                    },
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
                PrimaryButton(
                    text = stringResource(Res.string.register_team_to_login),
                    onClick = onLoginClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        RegistrationStepCard(
            stepNumber = 2,
            title = stringResource(Res.string.register_team_hosts_title),
            description = stringResource(Res.string.register_team_hosts_description),
            isComplete = hostStepComplete,
            isActive = teamStepComplete && !hostStepComplete,
            isEnabled = hostStepEnabled,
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

        RegistrationStepCard(
            stepNumber = 3,
            title = stringResource(Res.string.register_team_step_email_title),
            description = stringResource(Res.string.register_team_email_description),
            isComplete = emailStepComplete,
            isActive = hostStepComplete,
            isEnabled = hostStepComplete,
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
            PrimaryButton(
                text = stringResource(Res.string.register_team_continue),
                enabled = state.canSubmitRegistration,
                onClick = { onEvent(RegisterTeamScreenEvent.SubmitRegistration) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (state.isRegistrationComplete) {
            Text(
                text = stringResource(Res.string.register_team_registration_done),
                color = AppColors.PrimaryDarkColor,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.heightIn(DimensionsImplementation.spacing.spacingS))
    }
}

@Composable
private fun RegistrationStepCard(
    stepNumber: Int,
    title: String,
    description: String,
    isComplete: Boolean,
    isActive: Boolean,
    isEnabled: Boolean,
    content: @Composable () -> Unit,
) {
    val cardColor by animateColorAsState(
        if (isActive) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainerLow,
        label = "RegistrationStepBackground",
    )
    val contentAlpha = if (isEnabled) 1f else 0.58f

    Card(
        modifier =
        Modifier
            .fillMaxWidth()
            .alpha(contentAlpha),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = cardColor),
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(DimensionsImplementation.spacing.spacingS),
            verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXS),
            ) {
                RegistrationStepIndicator(
                    stepNumber = stepNumber,
                    isComplete = isComplete,
                    isActive = isActive,
                    isEnabled = isEnabled,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing4XS),
                ) {
                    Text(
                        text = stringResource(Res.string.register_team_step_label, stepNumber),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = title,
                        style = AppTextStyles.bodyLargeBold(),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = description,
                        style = AppTextStyles.bodyMedium(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (isEnabled) {
                content()
            }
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
        )
    }
}

@Composable
private fun RegistrationStepIndicator(
    stepNumber: Int,
    isComplete: Boolean,
    isActive: Boolean,
    isEnabled: Boolean,
) {
    val backgroundColor =
        when {
            isComplete -> MaterialTheme.colorScheme.primary
            isActive -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outlineVariant
        }
    val contentColor =
        when {
            isComplete || isActive -> MaterialTheme.colorScheme.onPrimary
            isEnabled -> MaterialTheme.colorScheme.onSurfaceVariant
            else -> MaterialTheme.colorScheme.outline
        }

    Box(
        modifier =
        Modifier
            .size(32.dp)
            .background(backgroundColor, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (isComplete) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
        } else {
            Text(
                text = stepNumber.toString(),
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
            )
        }
    }
}

@ComponentPreviews
@Composable
fun RegistrationStepCardIsCompletePreview() = AppPreview {
    Surface {
        RegistrationStepCard(
            stepNumber = 1,
            title = "Step Title",
            description = "This is a description of the step.",
            isComplete = true,
            isActive = false,
            isEnabled = false,
        ) {
            Text("Step content goes here.")
        }
    }
}

@ComponentPreviews
@Composable
fun RegistrationStepCardIsActivePreview() = AppPreview {
    Surface {
        RegistrationStepCard(
            stepNumber = 1,
            title = "Step Title",
            description = "This is a description of the step.",
            isComplete = false,
            isActive = true,
            isEnabled = false,
        ) {
            Text("Step content goes here.")
        }
    }
}

@ComponentPreviews
@Composable
fun RegistrationStepCardIsEnabledPreview() = AppPreview {
    Surface {
        RegistrationStepCard(
            stepNumber = 1,
            title = "Step Title",
            description = "This is a description of the step.",
            isComplete = false,
            isActive = false,
            isEnabled = true,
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
