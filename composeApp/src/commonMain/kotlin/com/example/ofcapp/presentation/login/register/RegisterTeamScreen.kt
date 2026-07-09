package com.example.ofcapp.presentation.login.register

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.components.buttons.SecondaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.AppColors
import com.example.ofcapp.utils.AppTextStyles
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.common_clear_text
import ofcapp.composeapp.generated.resources.login_club_search_loading
import ofcapp.composeapp.generated.resources.register_team_already_registered
import ofcapp.composeapp.generated.resources.register_team_contact_missing
import ofcapp.composeapp.generated.resources.register_team_continue
import ofcapp.composeapp.generated.resources.register_team_email_label
import ofcapp.composeapp.generated.resources.register_team_hosts_title
import ofcapp.composeapp.generated.resources.register_team_missing_hint
import ofcapp.composeapp.generated.resources.register_team_players_loading
import ofcapp.composeapp.generated.resources.register_team_registration_done
import ofcapp.composeapp.generated.resources.register_team_search_label
import ofcapp.composeapp.generated.resources.register_team_title
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterTeamScreen(
    viewModel: RegisterTeamScreenViewModel,
    onTeamRegistered: (String) -> Unit,
) {
    val state = viewModel.state
    var expanded by remember { mutableStateOf(false) }
    var dropdownAnchorWidthPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(state.isRegistrationComplete) {
        if (state.isRegistrationComplete) {
            state.selectedClub?.let { club -> onTeamRegistered(club.key) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = DimensionsImplementation.spacing.spacingM),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacingS, Alignment.Top),
    ) {
        if (!state.players.isNotEmpty()) {
            Text(
                text = "Hier kannst du nach deinem Team suchen und für die Club Team Rating App registrieren.",
                style = AppTextStyles.bodyLarge(),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { shouldExpand -> expanded = shouldExpand },
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedTextField(
                value = state.teamSearchQuery,
                onValueChange = {
                    viewModel.onEvent(RegisterTeamScreenEvent.UpdateTeamSearchQuery(it))
                    expanded = true
                },
                label = { Text(stringResource(Res.string.register_team_search_label)) },
                shape = RoundedCornerShape(12.dp),
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = AppColors.PrimaryDarkColor,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedLabelColor = AppColors.PrimaryDarkColor,
                ),
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (state.teamSearchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { viewModel.onEvent(RegisterTeamScreenEvent.UpdateTeamSearchQuery("")) },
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
                modifier = Modifier
                    .menuAnchor(
                        type = ExposedDropdownMenuAnchorType.PrimaryEditable,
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
                properties = PopupProperties(focusable = false),
                containerColor = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(12.dp),
                tonalElevation = DimensionsImplementation.spacing.spacing3XS,
                shadowElevation = DimensionsImplementation.spacing.spacingXXS,
                modifier = Modifier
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
                            colors = MenuDefaults.itemColors(
                                textColor = MaterialTheme.colorScheme.onSurface,
                                trailingIconColor = MaterialTheme.colorScheme.primary,
                            ),
                            onClick = {
                                viewModel.onEvent(RegisterTeamScreenEvent.SelectTeam(club.key))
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
            SecondaryButton(
                text = stringResource(Res.string.register_team_contact_missing),
                onClick = {
                    uriHandler.openUri(buildMissingTeamMailUri(state.teamSearchQuery))
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (state.isPlayersLoading) {
            CircularProgressIndicator()
            Text(
                text = stringResource(Res.string.register_team_players_loading),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (state.players.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.register_team_hosts_title),
                style = AppTextStyles.titleLargeBold(),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Bestimme im nächsten Schritt, welche Spieler die Rolle des Host-Nutzers übernehmen sollen. " +
                        "Hosts haben besondere Rechte: Sie können Umfragen starten sowie beenden und geben die Zugangsdaten " +
                        "sicher an alle Teamkollegen weiter.",
                style = AppTextStyles.bodyLarge(),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(DimensionsImplementation.spacing.spacing3XS),
            ) {
                state.players.forEach { playerName ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = playerName in state.selectedHostPlayers,
                            onCheckedChange = { viewModel.onEvent(RegisterTeamScreenEvent.ToggleHostPlayer(playerName)) },
                        )
                        Text(
                            text = playerName,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }

            OutlinedTextField(
                value = state.email,
                onValueChange = { viewModel.onEvent(RegisterTeamScreenEvent.UpdateEmail(it)) },
                label = { Text(stringResource(Res.string.register_team_email_label)) },
                keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Email),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = TextFieldDefaults.colors(
                    focusedIndicatorColor = AppColors.PrimaryDarkColor,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedLabelColor = AppColors.PrimaryDarkColor,
                ),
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

        if (state.isRegistrationComplete) {
            Text(
                text = stringResource(Res.string.register_team_registration_done),
                color = AppColors.PrimaryDarkColor,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        PrimaryButton(
            text = stringResource(Res.string.register_team_continue),
            enabled = state.canSubmitRegistration,
            onClick = { viewModel.onEvent(RegisterTeamScreenEvent.SubmitRegistration) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun buildMissingTeamMailUri(teamSearchQuery: String): String {
    val subject = "Mannschaft nicht gefunden"
    val body = listOf(
        "Hallo,",
        "",
        "ich kann meine Mannschaft in der Registrierung nicht finden.",
        "",
        "Gesuchte Mannschaft: ${teamSearchQuery.trim()}",
    ).joinToString("\n")

    return "mailto:$TEAM_REGISTRATION_CONTACT_EMAIL" +
            "?subject=${subject.encodeMailToQueryValue()}" +
            "&body=${body.encodeMailToQueryValue()}"
}

private fun String.encodeMailToQueryValue(): String = buildString {
    this@encodeMailToQueryValue.forEach { char ->
        when {
            char.isLetterOrDigit() -> append(char)
            char == ' ' -> append("%20")
            char == '\n' -> append("%0D%0A")
            char in "-_.~" -> append(char)
            char.code <= 0x7F -> append("%").append(char.code.toString(16).uppercase().padStart(2, '0'))
            else -> append(char)
        }
    }
}

private const val TEAM_REGISTRATION_CONTACT_EMAIL = "safak199244@googlemail.com"
