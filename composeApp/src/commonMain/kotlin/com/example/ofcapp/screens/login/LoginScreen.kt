package com.example.ofcapp.screens.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ofcapp.auth.PlayerDirectory
import com.example.ofcapp.components.buttons.PrimaryButton
import com.example.ofcapp.dimensions.DimensionsImplementation
import com.example.ofcapp.utils.AppColors
import ofcapp.composeapp.generated.resources.Res
import ofcapp.composeapp.generated.resources.login_locked_seconds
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
    var clubExpanded by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }
    var clubDropdownAnchorWidthPx by remember { mutableStateOf(0) }
    var dropdownAnchorWidthPx by remember { mutableStateOf(0) }
    val density = LocalDensity.current

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let {
            viewModel.onEvent(LoginEvent.ConsumeError)
        }
    }

    LaunchedEffect(state.isLoggedIn) {
        if (state.isLoggedIn) {
            onLoginSuccess()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier =
            Modifier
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
                    colors =
                    TextFieldDefaults.colors(
                        focusedIndicatorColor = AppColors.PrimaryGreenDark,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedLabelColor = AppColors.PrimaryGreenDark,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    value = state.selectedClub?.displayName.orEmpty(),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Mannschaft") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = clubExpanded)
                    },
                    modifier =
                    Modifier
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
                    containerColor = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(12.dp),
                    onDismissRequest = { clubExpanded = false },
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
                    tonalElevation = DimensionsImplementation.spacing.spacing3XS,
                    shadowElevation = DimensionsImplementation.spacing.spacingXXS,
                ) {
                    state.clubs.forEachIndexed { index, club ->
                        val isSelected = club.key == state.selectedClubKey
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = club.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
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
                            colors =
                            MenuDefaults.itemColors(
                                textColor = MaterialTheme.colorScheme.onSurface,
                                trailingIconColor = MaterialTheme.colorScheme.primary,
                            ),
                            onClick = {
                                viewModel.onEvent(LoginEvent.SelectClub(club.key))
                                clubExpanded = false
                            },
                        )

                        if (index < state.clubs.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))

            if (state.isPlayersLoading) {
                PlayerDataLoadingAnimation(modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))
            }

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = {
                    if (!state.isPlayersLoading) {
                        expanded = !expanded
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                val selectedPlayerHasPassword =
                    PlayerDirectory.hasPasswordFor(
                        playerName = state.selectedPlayer,
                        clubKey = state.selectedClubKey,
                    )

                OutlinedTextField(
                    colors =
                    TextFieldDefaults.colors(
                        focusedIndicatorColor = AppColors.PrimaryGreenDark,
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedLabelColor = AppColors.PrimaryGreenDark,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    value = state.selectedPlayer,
                    onValueChange = {},
                    readOnly = true,
                    enabled = !state.isPlayersLoading,
                    label = { Text(stringResource(Res.string.login_user_label)) },
                    leadingIcon = {
                        PlayerPasswordDot(hasPassword = selectedPlayerHasPassword)
                    },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    },
                    modifier =
                    Modifier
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
                    containerColor = MaterialTheme.colorScheme.surface,
                    onDismissRequest = { expanded = false },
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
                    shape = RoundedCornerShape(12.dp),
                    tonalElevation = DimensionsImplementation.spacing.spacing3XS,
                    shadowElevation = DimensionsImplementation.spacing.spacingXXS,
                ) {
                    state.players.sorted().forEachIndexed { index, player ->
                        val isSelected = player == state.selectedPlayer
                        val hasPassword =
                            PlayerDirectory.hasPasswordFor(
                                playerName = player,
                                clubKey = state.selectedClubKey,
                            )
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PlayerPasswordDot(hasPassword = hasPassword)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = player,
                                        style = MaterialTheme.typography.bodyLarge,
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
                            colors =
                            MenuDefaults.itemColors(
                                textColor = MaterialTheme.colorScheme.onSurface,
                                trailingIconColor = MaterialTheme.colorScheme.primary,
                            ),
                            onClick = {
                                viewModel.onEvent(LoginEvent.SelectPlayer(player))
                                expanded = false
                            },
                        )

                        if (index < state.players.lastIndex) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXS))

            OutlinedTextField(
                value = state.passwordInput,
                shape = RoundedCornerShape(12.dp),
                onValueChange = { viewModel.onEvent(LoginEvent.UpdatePassword(it)) },
                label = { Text(stringResource(Res.string.login_password_label)) },
                keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.NumberPassword),
                visualTransformation = if (state.passwordInput.isEmpty()) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                enabled = !state.isLockedOut && !state.isPlayersLoading,
                modifier = Modifier.fillMaxWidth(),
                colors =
                TextFieldDefaults.colors(
                    focusedIndicatorColor = AppColors.PrimaryGreenDark,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedLabelColor = AppColors.PrimaryGreenDark,
                ),
            )

            if (state.isLockedOut) {
                Spacer(modifier = Modifier.height(DimensionsImplementation.spacing.spacingXXS))
                Text(
                    text =
                    stringResource(
                        Res.string.login_locked_seconds,
                        state.lockoutSecondsRemaining,
                    ),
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
        }
    }
}

@Composable
private fun PlayerDataLoadingAnimation(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "player-data-loading")
    val alpha =
        transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "player-data-alpha",
        )

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        repeat(2) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .alpha(alpha.value)
                        .background(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(6.dp),
                        ),
            )
        }
    }
}

@Composable
private fun PlayerPasswordDot(hasPassword: Boolean) {
    val dotColor = if (hasPassword) AppColors.SoftGreen else MaterialTheme.colorScheme.error
    Spacer(
        modifier =
            Modifier
                .size(10.dp)
                .background(color = dotColor, shape = CircleShape),
    )
}

