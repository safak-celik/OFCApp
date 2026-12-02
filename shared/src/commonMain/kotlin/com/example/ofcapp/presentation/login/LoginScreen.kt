@file:Suppress("UNUSED_VALUE", "UNUSED_VARIABLE", "ASSIGNED_VALUE_IS_NEVER_READ")

package com.example.ofcapp.presentation.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.Info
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.example.ofcapp.analytics.AnalyticsManager
import com.example.ofcapp.analytics.AnalyticsScreen
import com.example.ofcapp.analytics.AuthAnalyticsEvent
import com.example.ofcapp.analytics.TrackScreenView
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.components.appGlassPalette
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.config.ClubDefinition
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.presentation.login.component.LoginDataLoadingAnimation
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.preview.AppPreview
import com.example.ofcapp.utils.preview.ScreenPreviews
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.common_clear_text
import ofcapp.composeapp.generated.resources.common_retry
import ofcapp.composeapp.generated.resources.login_club_label
import ofcapp.composeapp.generated.resources.login_host_names_separator
import ofcapp.composeapp.generated.resources.login_locked_seconds
import ofcapp.composeapp.generated.resources.login_non_host_contact_hint
import ofcapp.composeapp.generated.resources.login_password_hide
import ofcapp.composeapp.generated.resources.login_password_label
import ofcapp.composeapp.generated.resources.login_password_show
import ofcapp.composeapp.generated.resources.login_register_team_not_found
import ofcapp.composeapp.generated.resources.login_submit
import ofcapp.composeapp.generated.resources.login_user_label
import org.jetbrains.compose.resources.stringResource

private val passwordMaskTransformation = OutputTransformation {
    replace(0, length, "•".repeat(length))
}

private val passwordInputTransformation = InputTransformation {
    val input = asCharSequence().toString()
    val filteredInput = input.filter(Char::isDigit).take(6)
    if (input != filteredInput) {
        replace(0, length, filteredInput)
    }
}

@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onLoginSuccess: () -> Unit,
    onRegisterTeamClick: (String) -> Unit = {},
) {
    TrackScreenView(AnalyticsScreen.LOGIN)

    val state = viewModel.state
    val selectedPlayerIsHost =
        state.selectedPlayer.isNotBlank() &&
            state.selectedClubKey.isNotBlank() &&
            PlayerDirectory.isHost(state.selectedPlayer, state.selectedClubKey)
    val hostContacts =
        if (state.selectedClubKey.isNotBlank()) {
            PlayerDirectory.hostContactsForClub(state.selectedClubKey)
        } else {
            emptyList()
        }
    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { viewModel.onEvent(LoginEvent.ConsumeError) }
    }

    LaunchedEffect(state.isLoggedIn) {
        if (state.isLoggedIn) {
            AnalyticsManager.logEvent(AuthAnalyticsEvent.LOGIN_SUCCEEDED)
            onLoginSuccess()
        }
    }

    LoginScreenContent(
        state = state,
        passwordTextFieldState = viewModel.passwordTextFieldState,
        selectedPlayerIsHost = selectedPlayerIsHost,
        hostContacts = hostContacts,
        onEvent = { event ->
            if (event == LoginEvent.SubmitLogin) {
                AnalyticsManager.logEvent(AuthAnalyticsEvent.LOGIN_SUBMIT_CLICKED)
            }
            viewModel.onEvent(event)
        },
        onRegisterTeamClick = onRegisterTeamClick,
    )
}

@Composable
private fun LoginScreenContent(
    state: LoginViewState,
    selectedPlayerIsHost: Boolean,
    hostContacts: List<String>,
    onEvent: (LoginEvent) -> Unit,
    onRegisterTeamClick: (String) -> Unit = {},
    passwordTextFieldState: TextFieldState = rememberTextFieldState(initialText = state.passwordInput),
) {
    var clubExpanded by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var passwordVisible by remember { mutableStateOf(false) }
    var clubDropdownAnchorWidthPx by remember { mutableStateOf(0) }
    var dropdownAnchorWidthPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val isClubSelected = state.selectedClubKey.isNotBlank()
    val canSelectPlayer = isClubSelected && (!state.isPlayersLoading || state.players.isNotEmpty())
    val shouldShowHostContactHint =
        isClubSelected &&
            state.selectedPlayer.isNotBlank() &&
            !state.isPlayersLoading &&
            !selectedPlayerIsHost &&
            hostContacts.isNotEmpty()

    Column(
        modifier =
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        ExposedDropdownMenuBox(
            expanded = clubExpanded,
            onExpandedChange = { shouldExpand ->
                clubExpanded = shouldExpand
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            val glass = appGlassPalette()
            val glassContainerColor =
                if (glass.isEnabled) glass.containerColor else MaterialTheme.colorScheme.surface
            OutlinedTextField(
                value = state.clubSearchQuery,
                onValueChange = {
                    onEvent(LoginEvent.UpdateClubSearchQuery(it))
                    clubExpanded = true
                },
                label = { Text(stringResource(Res.string.login_club_label)) },
                shape = RoundedCornerShape(12.dp),
                colors =
                TextFieldDefaults.colors(
                    focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                    focusedContainerColor = glassContainerColor,
                    unfocusedContainerColor = glassContainerColor,
                    disabledContainerColor = glassContainerColor,
                    errorContainerColor = glassContainerColor,
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                ),
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.clubSearchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onEvent(LoginEvent.UpdateClubSearchQuery("")) },
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(Res.string.common_clear_text),
                                )
                            }
                        }
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = clubExpanded)
                    }
                },
                modifier =
                Modifier
                    .menuAnchor(
                        type = ExposedDropdownMenuAnchorType.PrimaryEditable,
                        enabled = true,
                    ).onGloballyPositioned { coordinates ->
                        clubDropdownAnchorWidthPx = coordinates.size.width
                    }.fillMaxWidth(),
            )

            DropdownMenu(
                expanded = clubExpanded,
                onDismissRequest = { clubExpanded = false },
                properties = PopupProperties(focusable = false),
                containerColor = glassContainerColor,
                shape = RoundedCornerShape(12.dp),
                tonalElevation = DimensionsImplementation.spacing.spacing3XS,
                shadowElevation = DimensionsImplementation.spacing.spacingXXS,
                modifier =
                Modifier
                    .heightIn(max = 300.dp)
                    .then(
                        if (clubDropdownAnchorWidthPx > 0) {
                            Modifier.width(with(density) { clubDropdownAnchorWidthPx.toDp() })
                        } else {
                            Modifier
                        },
                    ),
            ) {
                state.filteredClubs.forEachIndexed { index, club ->
                    val isSelected = club.key == state.selectedClubKey
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = club.displayName,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                fontStyle = if (isSelected) FontStyle.Italic else FontStyle.Normal,
                            )
                        },
                        trailingIcon = {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                        colors =
                        MenuDefaults.itemColors(
                            textColor = MaterialTheme.colorScheme.onSurface,
                            trailingIconColor = MaterialTheme.colorScheme.primary,
                        ),
                        onClick = {
                            onEvent(LoginEvent.SelectClub(club.key))
                            clubExpanded = false
                            focusManager.clearFocus()
                        },
                    )
                    if (index < state.filteredClubs.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))

        if (state.clubSearchQuery.isNotBlank() && state.filteredClubs.isEmpty()) {
            TextButton(
                onClick = { onRegisterTeamClick(state.clubSearchQuery.trim()) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(Res.string.login_register_team_not_found))
            }
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
        }

        if (state.isPlayersLoading) {
            LoginDataLoadingAnimation(modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
        }
        state.playerNamesError?.let { message ->
            Text(message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { onEvent(LoginEvent.RetryPlayerNames) }, enabled = !state.isPlayersLoading) {
                Text(stringResource(Res.string.common_retry))
            }
        }

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { shouldExpand ->
                if (canSelectPlayer) {
                    expanded = shouldExpand
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            val glass = appGlassPalette()
            val glassContainerColor =
                if (glass.isEnabled) glass.containerColor else MaterialTheme.colorScheme.surface
            OutlinedTextField(
                maxLines = 1,
                value = state.playerSearchQuery,
                onValueChange = {
                    onEvent(LoginEvent.UpdatePlayerSearchQuery(it))
                    if (canSelectPlayer) {
                        expanded = true
                    }
                },
                enabled = canSelectPlayer,
                label = { Text(stringResource(Res.string.login_user_label)) },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.playerSearchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onEvent(LoginEvent.UpdatePlayerSearchQuery("")) },
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(Res.string.common_clear_text),
                                )
                            }
                        }
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors =
                TextFieldDefaults.colors(
                    focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                    focusedContainerColor = glassContainerColor,
                    unfocusedContainerColor = glassContainerColor,
                    disabledContainerColor = glassContainerColor,
                    errorContainerColor = glassContainerColor,
                    focusedLabelColor = MaterialTheme.colorScheme.primary,
                ),
                modifier =
                Modifier
                    .menuAnchor(
                        type = ExposedDropdownMenuAnchorType.PrimaryEditable,
                        enabled = canSelectPlayer,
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
                    .heightIn(max = 350.dp)
                    .then(
                        if (dropdownAnchorWidthPx > 0) {
                            Modifier.width(with(density) { dropdownAnchorWidthPx.toDp() })
                        } else {
                            Modifier
                        },
                    ),
            ) {
                state.filteredPlayers.forEachIndexed { index, player ->
                    val isSelected = player == state.selectedPlayer
                    DropdownMenuItem(
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = player,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    fontStyle = if (isSelected) FontStyle.Italic else FontStyle.Normal,
                                )
                            }
                        },
                        trailingIcon = {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                        colors =
                        MenuDefaults.itemColors(
                            textColor = MaterialTheme.colorScheme.onSurface,
                            trailingIconColor = MaterialTheme.colorScheme.primary,
                        ),
                        onClick = {
                            onEvent(LoginEvent.SelectPlayer(player))
                            expanded = false
                            focusManager.clearFocus()
                        },
                    )
                    if (index < state.filteredPlayers.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))

        if (shouldShowHostContactHint) {
            val hostSeparator = stringResource(Res.string.login_host_names_separator)
            val hostNames = hostContacts.joinToString(" $hostSeparator ")
            val localizedHint = stringResource(Res.string.login_non_host_contact_hint, hostNames)
            val hostNamesStartIndex = localizedHint.indexOf(hostNames)
            val hintText =
                buildAnnotatedString {
                    if (hostNamesStartIndex >= 0) {
                        append(localizedHint.substring(0, hostNamesStartIndex))
                        withStyle(
                            SpanStyle(
                                textDecoration = TextDecoration.Underline,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        ) {
                            append(hostNames)
                        }
                        append(localizedHint.substring(hostNamesStartIndex + hostNames.length))
                    } else {
                        append(localizedHint)
                    }
                }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingXXS),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = AppColors.ErrorColor,
                )
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppColors.ErrorColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
        }

        OutlinedTextField(
            state = passwordTextFieldState,
            label = { Text(stringResource(Res.string.login_password_label)) },
            keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.NumberPassword),
            inputTransformation = passwordInputTransformation,
            outputTransformation = if (passwordVisible) null else passwordMaskTransformation,
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.passwordInput.isNotEmpty()) {
                        IconButton(
                            onClick = { onEvent(LoginEvent.UpdatePassword("")) },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(Res.string.common_clear_text),
                            )
                        }
                    }
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription =
                            stringResource(
                                if (passwordVisible) {
                                    Res.string.login_password_hide
                                } else {
                                    Res.string.login_password_show
                                },
                            ),
                        )
                    }
                }
            },
            lineLimits = TextFieldLineLimits.SingleLine,
            enabled = isClubSelected && !state.isLockedOut && !state.isPlayersLoading,
            shape = RoundedCornerShape(12.dp),
            colors =
            TextFieldDefaults.colors(
                focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedLabelColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        if (state.isLockedOut) {
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
            Text(
                text = stringResource(Res.string.login_locked_seconds, state.lockoutSecondsRemaining),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

        if (state.isLoading && !state.isLoggedIn) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
        }

        PrimaryButton(
            text = stringResource(Res.string.login_submit),
            onClick = {
                onEvent(LoginEvent.SubmitLogin)
            },
            enabled = state.canSubmit,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun previewLoginState() = LoginViewState(
    clubs = listOf(ClubDefinition("preview", "0", "common-gen5", "Example FC")),
    selectedClubKey = "preview",
    players = listOf("Alex", "Sam", "Jordan"),
    selectedPlayer = "Alex",
    passwordInput = "123456",
    failedAttempts = 0,
    lockoutRound = 0,
    lockoutSecondsRemaining = 0,
    isLoading = false,
    isPlayersLoading = false,
    playerNamesError = null,
    isSessionResolved = true,
    isLoggedIn = false,
    errorMessage = null,
    clubSearchQuery = "Example FC",
    playerSearchQuery = "Alex",
    blockedClubKeys = emptySet(),
)

@ScreenPreviews
@Composable
private fun LoginScreenPreview() {
    AppPreview { LoginScreenContent(previewLoginState(), false, listOf("Sam"), {}) }
}

@ScreenPreviews
@Composable
private fun LoginHostScreenPreview() {
    AppPreview { LoginScreenContent(previewLoginState(), true, listOf("Alex"), {}) }
}

@ScreenPreviews
@Composable
private fun LoginLoadingScreenPreview() {
    AppPreview { LoginScreenContent(previewLoginState().copy(isPlayersLoading = true), false, emptyList(), {}) }
}

@ScreenPreviews
@Composable
private fun LoginLockedScreenPreview() {
    AppPreview { LoginScreenContent(previewLoginState().copy(lockoutSecondsRemaining = 45), true, emptyList(), {}) }
}
