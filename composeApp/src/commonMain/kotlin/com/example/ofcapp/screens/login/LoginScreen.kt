@file:Suppress("UNUSED_VALUE", "UNUSED_VARIABLE", "ASSIGNED_VALUE_IS_NEVER_READ")

package com.example.ofcapp.screens.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.screens.login.component.LoginDataLoadingAnimation
import com.example.ofcapp.screens.login.component.LoginHostAccessSection
import com.example.ofcapp.utils.AppColors
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.login_locked_seconds
import ofcapp.composeapp.generated.resources.login_host_names_separator
import ofcapp.composeapp.generated.resources.login_non_host_contact_hint
import ofcapp.composeapp.generated.resources.login_password_label
import ofcapp.composeapp.generated.resources.login_submit
import ofcapp.composeapp.generated.resources.login_title
import ofcapp.composeapp.generated.resources.login_user_label
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    viewModel: LoginViewModel,
    onLoginSuccess: () -> Unit,
) {
    val state = viewModel.state
    var rememberedClubKey by rememberSerializable { mutableStateOf(state.selectedClubKey) }
    var rememberedPlayer by rememberSerializable { mutableStateOf(state.selectedPlayer) }
    var clubExpanded by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var clubDropdownAnchorWidthPx by remember { mutableStateOf(0) }
    var dropdownAnchorWidthPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val availableClubKeys = remember(state.clubs) { state.clubs.map { it.key }.toSet() }
    val availablePlayers = remember(state.players) { state.players.toSet() }
    val isClubSelected = state.selectedClubKey.isNotBlank()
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
    val shouldShowHostContactHint =
        isClubSelected &&
            state.selectedPlayer.isNotBlank() &&
            !state.isPlayersLoading &&
            !selectedPlayerIsHost &&
            hostContacts.isNotEmpty()
    val hasPendingSavedClubSelection =
        rememberedClubKey.isNotBlank() && rememberedClubKey in availableClubKeys && rememberedClubKey != state.selectedClubKey

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { viewModel.onEvent(LoginEvent.ConsumeError) }
    }

    LaunchedEffect(rememberedClubKey, availableClubKeys, state.selectedClubKey, state.isLoggedIn) {
        if (state.isLoggedIn) {
            rememberedClubKey = state.selectedClubKey
            return@LaunchedEffect
        }

        val savedClubKey = rememberedClubKey
        when {
            savedClubKey.isBlank() -> rememberedClubKey = state.selectedClubKey
            savedClubKey !in availableClubKeys -> rememberedClubKey = state.selectedClubKey
            savedClubKey != state.selectedClubKey -> viewModel.onEvent(LoginEvent.SelectClub(savedClubKey))
        }
    }

    LaunchedEffect(
        rememberedPlayer,
        availablePlayers,
        state.selectedPlayer,
        state.isPlayersLoading,
        state.isLoggedIn,
        hasPendingSavedClubSelection,
    ) {
        if (state.isLoggedIn) {
            rememberedPlayer = state.selectedPlayer
            return@LaunchedEffect
        }
        if (state.isPlayersLoading || hasPendingSavedClubSelection) return@LaunchedEffect

        val savedPlayer = rememberedPlayer
        when {
            savedPlayer.isBlank() -> rememberedPlayer = state.selectedPlayer
            savedPlayer !in availablePlayers -> rememberedPlayer = state.selectedPlayer
            savedPlayer != state.selectedPlayer -> viewModel.onEvent(LoginEvent.SelectPlayer(savedPlayer))
        }
    }

    LaunchedEffect(state.isLoggedIn) {
        if (state.isLoggedIn) onLoginSuccess()
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top,
        ) {
            Text(
                text = stringResource(Res.string.login_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingS))

            ExposedDropdownMenuBox(
                expanded = clubExpanded,
                onExpandedChange = { clubExpanded = !clubExpanded },
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = state.selectedClub?.displayName.orEmpty(),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Mannschaft") },
                    shape = RoundedCornerShape(12.dp),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = AppColors.PrimaryGreenDark,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedLabelColor = AppColors.PrimaryGreenDark,
                    ),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = clubExpanded) },
                    modifier = Modifier
                        .menuAnchor(
                            type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                            enabled = true,
                        )
                        .onGloballyPositioned { coordinates ->
                            clubDropdownAnchorWidthPx = coordinates.size.width
                        }
                        .fillMaxWidth(),
                )

                DropdownMenu(
                    expanded = clubExpanded,
                    onDismissRequest = { clubExpanded = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    tonalElevation = DimensionsImplementation.spacing.spacing3XS,
                    shadowElevation = DimensionsImplementation.spacing.spacingXXS,
                    modifier = Modifier
                        .heightIn(max = 300.dp)
                        .then(
                            if (clubDropdownAnchorWidthPx > 0) {
                                Modifier.width(with(density) { clubDropdownAnchorWidthPx.toDp() })
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    state.clubs.forEachIndexed { index, club ->
                        val isSelected = club.key == state.selectedClubKey
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = club.displayName,
                                    color = if (isSelected) AppColors.PrimaryGreenDark else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    fontStyle = if (isSelected) FontStyle.Italic else FontStyle.Normal,
                                )
                            },
                            trailingIcon = {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = AppColors.PrimaryGreenDark,
                                    )
                                }
                            },
                            colors = MenuDefaults.itemColors(
                                textColor = MaterialTheme.colorScheme.onSurface,
                                trailingIconColor = MaterialTheme.colorScheme.primary,
                            ),
                            onClick = {
                                rememberedClubKey = club.key
                                rememberedPlayer = ""
                                viewModel.onEvent(LoginEvent.SelectClub(club.key))
                                clubExpanded = false
                            },
                        )
                        if (index < state.clubs.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))

            if (state.isPlayersLoading) {
                LoginDataLoadingAnimation(modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
            }

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = {
                    if (isClubSelected && !state.isPlayersLoading) expanded = !expanded
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                OutlinedTextField(
                    value = state.selectedPlayer,
                    onValueChange = {},
                    readOnly = true,
                    enabled = isClubSelected && !state.isPlayersLoading,
                    label = { Text(stringResource(Res.string.login_user_label)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    shape = RoundedCornerShape(12.dp),
                    colors = TextFieldDefaults.colors(
                        focusedIndicatorColor = AppColors.PrimaryGreenDark,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedLabelColor = AppColors.PrimaryGreenDark,
                    ),
                    modifier = Modifier
                        .menuAnchor(
                            type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                            enabled = true,
                        )
                        .onGloballyPositioned { coordinates ->
                            dropdownAnchorWidthPx = coordinates.size.width
                        }
                        .fillMaxWidth(),
                )

                DropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    tonalElevation = DimensionsImplementation.spacing.spacing3XS,
                    shadowElevation = DimensionsImplementation.spacing.spacingXXS,
                    modifier = Modifier
                        .heightIn(max = 350.dp)
                        .then(
                            if (dropdownAnchorWidthPx > 0) {
                                Modifier.width(with(density) { dropdownAnchorWidthPx.toDp() })
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    val sortedPlayers = state.players.sortedBy { it.trim().lowercase() }
                    sortedPlayers.forEachIndexed { index, player ->
                        val isSelected = player == state.selectedPlayer
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = player,
                                        color = if (isSelected) AppColors.PrimaryGreenDark else MaterialTheme.colorScheme.onSurface,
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
                                        tint = AppColors.PrimaryGreenDark,
                                    )
                                }
                            },
                            colors = MenuDefaults.itemColors(
                                textColor = MaterialTheme.colorScheme.onSurface,
                                trailingIconColor = MaterialTheme.colorScheme.primary,
                            ),
                            onClick = {
                                rememberedPlayer = player
                                viewModel.onEvent(LoginEvent.SelectPlayer(player))
                                expanded = false
                            },
                        )
                        if (index < sortedPlayers.lastIndex) {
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
                        tint = AppColors.SoftRed,
                    )
                    Text(
                        text = hintText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = AppColors.SoftRed,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
            }

            OutlinedTextField(
                value = state.passwordInput,
                onValueChange = { viewModel.onEvent(LoginEvent.UpdatePassword(it)) },
                label = { Text(stringResource(Res.string.login_password_label)) },
                keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = if (state.passwordInput.isEmpty()) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                enabled = isClubSelected && !state.isLockedOut && !state.isPlayersLoading,
                shape = RoundedCornerShape(12.dp),
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = AppColors.PrimaryGreenDark,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedLabelColor = AppColors.PrimaryGreenDark,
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
                onClick = { viewModel.onEvent(LoginEvent.SubmitLogin) },
                enabled = state.canSubmit,
                modifier = Modifier.fillMaxWidth(),
            )

            LoginHostAccessSection(
                selectedPlayer = state.selectedPlayer,
                selectedClubKey = state.selectedClubKey,
                players = state.players,
                isPlayersLoading = state.isPlayersLoading,
            )
        }
    }
}
